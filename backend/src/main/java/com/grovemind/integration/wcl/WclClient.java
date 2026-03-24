package com.grovemind.integration.wcl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.*;
import com.grovemind.integration.wcl.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Client for the WCL GraphQL API v2.
 * Handles importing reports and fights, parsing data, and saving to the database.
 * Includes rate limit tracking to avoid exceeding the WCL API hourly budget.
 */
@Service
public class WclClient {

    private static final Logger log = LoggerFactory.getLogger(WclClient.class);
    private static final int RATE_LIMIT_BUDGET = 3600; // WCL hourly point budget
    private static final double RATE_LIMIT_THRESHOLD = 0.8;

    private final WebClient wclWebClient;
    private final ObjectMapper objectMapper;
    private final WclFightParser fightParser;
    private final FightRepository fightRepository;
    private final HealingEventRepository healingEventRepository;
    private final CooldownUsageRepository cooldownUsageRepository;
    private final DamageEventRepository damageEventRepository;
    private final HealerRepository healerRepository;
    private final TeamRepository teamRepository;

    // Rate limit tracking
    private final AtomicInteger pointsConsumed = new AtomicInteger(0);
    private final AtomicLong rateLimitResetTime = new AtomicLong(0);

    public WclClient(
            @Qualifier("wclWebClient") WebClient wclWebClient,
            ObjectMapper objectMapper,
            WclFightParser fightParser,
            FightRepository fightRepository,
            HealingEventRepository healingEventRepository,
            CooldownUsageRepository cooldownUsageRepository,
            DamageEventRepository damageEventRepository,
            HealerRepository healerRepository,
            TeamRepository teamRepository) {
        this.wclWebClient = wclWebClient;
        this.objectMapper = objectMapper;
        this.fightParser = fightParser;
        this.fightRepository = fightRepository;
        this.healingEventRepository = healingEventRepository;
        this.cooldownUsageRepository = cooldownUsageRepository;
        this.damageEventRepository = damageEventRepository;
        this.healerRepository = healerRepository;
        this.teamRepository = teamRepository;
    }

    /**
     * Fetch report metadata from WCL, returning a list of fights.
     */
    public WclReportResponse importReport(String reportCode) {
        checkRateLimit();

        String query = """
                {
                    reportData {
                        report(code: "%s") {
                            title
                            startTime
                            endTime
                            fights(killType: Encounters) {
                                id
                                name
                                encounterID
                                startTime
                                endTime
                                kill
                                difficulty
                                size
                            }
                        }
                    }
                }
                """.formatted(reportCode);

        JsonNode responseNode = executeGraphQL(query);
        JsonNode reportNode = responseNode.path("data").path("reportData").path("report");

        List<WclFightResponse> fights = new ArrayList<>();
        JsonNode fightsNode = reportNode.path("fights");
        if (fightsNode.isArray()) {
            for (JsonNode fightNode : fightsNode) {
                fights.add(new WclFightResponse(
                        fightNode.path("id").asInt(),
                        fightNode.path("name").asText(""),
                        fightNode.path("encounterID").asInt(),
                        fightNode.path("startTime").asLong(),
                        fightNode.path("endTime").asLong(),
                        fightNode.path("kill").asBoolean(),
                        fightNode.path("difficulty").asInt(),
                        fightNode.path("size").asInt()
                ));
            }
        }

        trackPoints(1);

        return new WclReportResponse(
                reportNode.path("title").asText(""),
                reportNode.path("startTime").asLong(),
                reportNode.path("endTime").asLong(),
                fights
        );
    }

    /**
     * Import a specific fight: fetch healing and damage events, parse them,
     * and save Fight + HealingEvent + CooldownUsage + DamageEvent entities.
     */
    @Transactional
    public Fight importFight(String reportCode, int fightId, Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found: " + teamId));

        // First get report metadata to find the fight details
        WclReportResponse report = importReport(reportCode);
        WclFightResponse fightMeta = report.fights().stream()
                .filter(f -> f.id() == fightId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Fight ID " + fightId + " not found in report " + reportCode));

        // Create and save the Fight entity
        Fight fight = new Fight();
        fight.setTeam(team);
        fight.setWclReportCode(reportCode);
        fight.setWclFightId(fightId);
        fight.setBossName(fightMeta.name());
        fight.setBossId(fightMeta.encounterID());
        fight.setDifficulty(mapDifficulty(fightMeta.difficulty()));
        fight.setRaidSize(fightMeta.size());
        fight.setDurationMs(fightMeta.endTime() - fightMeta.startTime());
        fight.setIsKill(fightMeta.kill());
        fight.setImportStatus(ImportStatus.PENDING);

        // Convert WCL epoch ms to LocalDateTime
        LocalDateTime startTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(report.startTime() + fightMeta.startTime()),
                ZoneOffset.UTC);
        fight.setStartTime(startTime);
        fight.setRaidNightDate(startTime.toLocalDate());
        fight.setCreatedAt(LocalDateTime.now());

        fight = fightRepository.save(fight);

        try {
            // Fetch healing events
            List<WclHealingEventResponse> healingEvents = fetchHealingEvents(reportCode, fightId,
                    fightMeta.startTime(), fightMeta.endTime());

            // Fetch damage events
            List<WclDamageEventResponse> damageEvents = fetchDamageEvents(reportCode, fightId,
                    fightMeta.startTime(), fightMeta.endTime());

            // Build healer lookup from healing event sources
            Map<Integer, Healer> healerLookup = buildHealerLookup(healingEvents, team);

            // Parse healing events
            List<HealingEvent> parsedHealing = fightParser.parseHealingEvents(
                    healingEvents, fight, fightMeta.startTime(), healerLookup);
            healingEventRepository.saveAll(parsedHealing);

            // Extract and save cooldown usages
            List<CooldownUsage> cooldowns = fightParser.extractCooldownUsages(parsedHealing);
            cooldownUsageRepository.saveAll(cooldowns);

            // Parse and save damage events
            List<DamageEvent> parsedDamage = fightParser.parseDamageEvents(
                    damageEvents, fight, fightMeta.startTime());
            damageEventRepository.saveAll(parsedDamage);

            fight.setImportStatus(ImportStatus.COMPLETE);
            log.info("Successfully imported fight {} from report {}: {} healing events, {} damage events, {} cooldowns",
                    fightId, reportCode, parsedHealing.size(), parsedDamage.size(), cooldowns.size());

        } catch (Exception e) {
            log.error("Error importing fight {} from report {}", fightId, reportCode, e);
            fight.setImportStatus(ImportStatus.FAILED);
        }

        return fightRepository.save(fight);
    }

    /**
     * Search WCL public rankings for benchmark kills matching the given criteria.
     */
    public List<BenchmarkFight> searchBenchmarkKills(BenchmarkCriteria criteria) {
        checkRateLimit();
        // This method would query WCL rankings API. Placeholder for now since
        // the full implementation depends on WCL's rankings GraphQL schema which
        // varies by season. The structure is ready for future implementation.
        log.info("Searching benchmark kills for boss: {}, difficulty: {}",
                criteria.getBossName(), criteria.getDifficulty());
        return List.of();
    }

    // -- Private helper methods --

    private List<WclHealingEventResponse> fetchHealingEvents(
            String reportCode, int fightId, long startTime, long endTime) {
        checkRateLimit();

        String query = """
                {
                    reportData {
                        report(code: "%s") {
                            events(
                                fightIDs: [%d]
                                startTime: %d
                                endTime: %d
                                dataType: Healing
                                limit: 10000
                            ) {
                                data
                                nextPageTimestamp
                            }
                        }
                    }
                }
                """.formatted(reportCode, fightId, startTime, endTime);

        List<WclHealingEventResponse> allEvents = new ArrayList<>();
        JsonNode responseNode = executeGraphQL(query);
        trackPoints(1);

        JsonNode eventsNode = responseNode.path("data").path("reportData")
                .path("report").path("events");
        JsonNode dataNode = eventsNode.path("data");

        if (dataNode.isArray()) {
            for (JsonNode eventNode : dataNode) {
                allEvents.add(parseHealingEventNode(eventNode));
            }
        }

        // Handle pagination
        Long nextPage = eventsNode.has("nextPageTimestamp") && !eventsNode.path("nextPageTimestamp").isNull()
                ? eventsNode.path("nextPageTimestamp").asLong() : null;
        while (nextPage != null) {
            checkRateLimit();
            String pageQuery = """
                    {
                        reportData {
                            report(code: "%s") {
                                events(
                                    fightIDs: [%d]
                                    startTime: %d
                                    endTime: %d
                                    dataType: Healing
                                    limit: 10000
                                ) {
                                    data
                                    nextPageTimestamp
                                }
                            }
                        }
                    }
                    """.formatted(reportCode, fightId, nextPage, endTime);

            responseNode = executeGraphQL(pageQuery);
            trackPoints(1);
            eventsNode = responseNode.path("data").path("reportData")
                    .path("report").path("events");
            dataNode = eventsNode.path("data");

            if (dataNode.isArray()) {
                for (JsonNode eventNode : dataNode) {
                    allEvents.add(parseHealingEventNode(eventNode));
                }
            }

            nextPage = eventsNode.has("nextPageTimestamp") && !eventsNode.path("nextPageTimestamp").isNull()
                    ? eventsNode.path("nextPageTimestamp").asLong() : null;
        }

        return allEvents;
    }

    private List<WclDamageEventResponse> fetchDamageEvents(
            String reportCode, int fightId, long startTime, long endTime) {
        checkRateLimit();

        String query = """
                {
                    reportData {
                        report(code: "%s") {
                            events(
                                fightIDs: [%d]
                                startTime: %d
                                endTime: %d
                                dataType: DamageTaken
                                limit: 10000
                            ) {
                                data
                                nextPageTimestamp
                            }
                        }
                    }
                }
                """.formatted(reportCode, fightId, startTime, endTime);

        List<WclDamageEventResponse> allEvents = new ArrayList<>();
        JsonNode responseNode = executeGraphQL(query);
        trackPoints(1);

        JsonNode eventsNode = responseNode.path("data").path("reportData")
                .path("report").path("events");
        JsonNode dataNode = eventsNode.path("data");

        if (dataNode.isArray()) {
            for (JsonNode eventNode : dataNode) {
                allEvents.add(parseDamageEventNode(eventNode));
            }
        }

        // Handle pagination
        Long nextPage = eventsNode.has("nextPageTimestamp") && !eventsNode.path("nextPageTimestamp").isNull()
                ? eventsNode.path("nextPageTimestamp").asLong() : null;
        while (nextPage != null) {
            checkRateLimit();
            String pageQuery = """
                    {
                        reportData {
                            report(code: "%s") {
                                events(
                                    fightIDs: [%d]
                                    startTime: %d
                                    endTime: %d
                                    dataType: DamageTaken
                                    limit: 10000
                                ) {
                                    data
                                    nextPageTimestamp
                                }
                            }
                        }
                    }
                    """.formatted(reportCode, fightId, nextPage, endTime);

            responseNode = executeGraphQL(pageQuery);
            trackPoints(1);
            eventsNode = responseNode.path("data").path("reportData")
                    .path("report").path("events");
            dataNode = eventsNode.path("data");

            if (dataNode.isArray()) {
                for (JsonNode eventNode : dataNode) {
                    allEvents.add(parseDamageEventNode(eventNode));
                }
            }

            nextPage = eventsNode.has("nextPageTimestamp") && !eventsNode.path("nextPageTimestamp").isNull()
                    ? eventsNode.path("nextPageTimestamp").asLong() : null;
        }

        return allEvents;
    }

    private WclHealingEventResponse parseHealingEventNode(JsonNode node) {
        return new WclHealingEventResponse(
                node.path("timestamp").asLong(),
                node.path("sourceID").asInt(),
                node.path("sourceName").asText(null),
                node.path("targetID").asInt(),
                node.path("targetName").asText(null),
                node.path("abilityGameID").asInt(),
                node.path("abilityName").asText(null),
                node.path("amount").asInt(0),
                node.path("overheal").asInt(0),
                node.path("type").asText("heal")
        );
    }

    private WclDamageEventResponse parseDamageEventNode(JsonNode node) {
        return new WclDamageEventResponse(
                node.path("timestamp").asLong(),
                node.path("sourceID").asInt(),
                node.path("sourceName").asText(null),
                node.path("sourceIsFriendly").asBoolean(false),
                node.path("targetID").asInt(),
                node.path("targetName").asText(null),
                node.path("abilityGameID").asInt(),
                node.path("abilityName").asText(null),
                node.path("amount").asInt(0),
                node.path("overkill").asInt(0),
                node.path("hitPoints").asInt(0),
                node.path("maxHitPoints").asInt(0)
        );
    }

    /**
     * Build a healer lookup map from WCL sourceIDs to Healer entities.
     * Creates new Healer entities for unknown healers.
     */
    private Map<Integer, Healer> buildHealerLookup(
            List<WclHealingEventResponse> events, Team team) {

        Map<Integer, Healer> lookup = new HashMap<>();
        List<Healer> existingHealers = healerRepository.findByTeamId(team.getId());

        // Get unique source names from events
        Map<Integer, String> sourceNames = new HashMap<>();
        for (WclHealingEventResponse event : events) {
            if (event.sourceName() != null && !sourceNames.containsKey(event.sourceID())) {
                sourceNames.put(event.sourceID(), event.sourceName());
            }
        }

        for (Map.Entry<Integer, String> entry : sourceNames.entrySet()) {
            String name = entry.getValue();
            // Try to find existing healer by character name
            Healer healer = existingHealers.stream()
                    .filter(h -> h.getCharacterName().equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null);

            if (healer == null) {
                // Create a placeholder healer
                healer = new Healer();
                healer.setTeam(team);
                healer.setCharacterName(name);
                healer.setClassName("Unknown");
                healer.setSpecName("Unknown");
                healer.setCreatedAt(LocalDateTime.now());
                healer.setUpdatedAt(LocalDateTime.now());
                healer = healerRepository.save(healer);
                existingHealers.add(healer);
            }

            lookup.put(entry.getKey(), healer);
        }

        return lookup;
    }

    private JsonNode executeGraphQL(String query) {
        String requestBody;
        try {
            requestBody = objectMapper.writeValueAsString(Map.of("query", query));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize GraphQL query", e);
        }

        String response = wclWebClient.post()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        try {
            return objectMapper.readTree(response);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse WCL GraphQL response", e);
        }
    }

    private void checkRateLimit() {
        long now = System.currentTimeMillis();
        if (now > rateLimitResetTime.get()) {
            pointsConsumed.set(0);
            rateLimitResetTime.set(now + 3600_000); // Reset in 1 hour
        }
        if (pointsConsumed.get() >= (int) (RATE_LIMIT_BUDGET * RATE_LIMIT_THRESHOLD)) {
            long waitMs = rateLimitResetTime.get() - now;
            log.warn("Approaching WCL rate limit ({}/{}), waiting {}ms",
                    pointsConsumed.get(), RATE_LIMIT_BUDGET, waitMs);
            try {
                Thread.sleep(Math.min(waitMs, 60_000)); // Wait at most 1 minute
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while waiting for rate limit reset", e);
            }
        }
    }

    private void trackPoints(int points) {
        pointsConsumed.addAndGet(points);
    }

    private String mapDifficulty(int difficulty) {
        return switch (difficulty) {
            case 1 -> "LFR";
            case 3 -> "Normal";
            case 4 -> "Heroic";
            case 5 -> "Mythic";
            default -> "Unknown";
        };
    }
}
