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
import java.util.regex.Pattern;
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
    private static final Pattern REPORT_CODE_PATTERN = Pattern.compile("^[a-zA-Z0-9]{10,20}$");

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

    private void validateReportCode(String reportCode) {
        if (reportCode == null || !REPORT_CODE_PATTERN.matcher(reportCode).matches()) {
            throw new IllegalArgumentException("Invalid WCL report code: " + reportCode);
        }
    }

    /**
     * Fetch report metadata from WCL, returning a list of fights.
     */
    public WclReportResponse importReport(String reportCode) {
        validateReportCode(reportCode);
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
        validateReportCode(reportCode);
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
            boolean healingImported = false;
            boolean damageImported = false;
            List<HealingEvent> parsedHealing = List.of();
            List<DamageEvent> parsedDamage = List.of();
            List<CooldownUsage> cooldowns = List.of();

            // Fetch and process healing events
            try {
                List<WclHealingEventResponse> healingEvents = fetchHealingEvents(reportCode, fightId,
                        fightMeta.startTime(), fightMeta.endTime());

                Map<Integer, Healer> healerLookup = buildHealerLookup(healingEvents, team);

                parsedHealing = fightParser.parseHealingEvents(
                        healingEvents, fight, fightMeta.startTime(), healerLookup);
                healingEventRepository.saveAll(parsedHealing);

                cooldowns = fightParser.extractCooldownUsages(parsedHealing);
                cooldownUsageRepository.saveAll(cooldowns);

                healingImported = true;
            } catch (Exception e) {
                log.error("Failed to import healing events for fight {} from report {}", fightId, reportCode, e);
            }

            // Fetch and process damage events
            try {
                List<WclDamageEventResponse> damageEvents = fetchDamageEvents(reportCode, fightId,
                        fightMeta.startTime(), fightMeta.endTime());

                parsedDamage = fightParser.parseDamageEvents(
                        damageEvents, fight, fightMeta.startTime());
                damageEventRepository.saveAll(parsedDamage);

                damageImported = true;
            } catch (Exception e) {
                log.error("Failed to import damage events for fight {} from report {}", fightId, reportCode, e);
            }

            // Determine import status based on what succeeded
            if (healingImported && damageImported) {
                fight.setImportStatus(ImportStatus.COMPLETE);
                log.info("Successfully imported fight {} from report {}: {} healing events, {} damage events, {} cooldowns",
                        fightId, reportCode, parsedHealing.size(), parsedDamage.size(), cooldowns.size());
            } else if (healingImported || damageImported) {
                fight.setImportStatus(ImportStatus.PARTIAL);
                log.warn("Partially imported fight {} from report {}: healing={}, damage={}",
                        fightId, reportCode, healingImported, damageImported);
            } else {
                fight.setImportStatus(ImportStatus.FAILED);
                log.error("Failed to import any events for fight {} from report {}", fightId, reportCode);
            }

        } catch (Exception e) {
            log.error("Error importing fight {} from report {}", fightId, reportCode, e);
            fight.setImportStatus(ImportStatus.FAILED);
        }

        return fightRepository.save(fight);
    }

    /**
     * Search WCL public rankings for benchmark kills matching the given criteria.
     * Queries the WCL rankings GraphQL endpoint for top kills filtered by
     * boss encounter, difficulty, raid size, and optional metric constraints.
     */
    public List<BenchmarkFight> searchBenchmarkKills(BenchmarkCriteria criteria) {
        checkRateLimit();

        log.info("Searching benchmark kills for boss: {}, difficulty: {}",
                criteria.getBossName(), criteria.getDifficulty());

        int difficultyId = mapDifficultyToId(criteria.getDifficulty());
        int page = 1;

        String query = """
                {
                    worldData {
                        encounter(id: %d) {
                            name
                            characterRankings(
                                difficulty: %d
                                size: %d
                                page: %d
                                metric: hps
                            )
                            fightRankings(
                                difficulty: %d
                                size: %d
                                page: %d
                            )
                        }
                    }
                }
                """.formatted(
                        findEncounterId(criteria.getBossName()),
                        difficultyId, criteria.getRaidSize(), page,
                        difficultyId, criteria.getRaidSize(), page);

        JsonNode responseNode = executeGraphQL(query);
        trackPoints(2);

        List<BenchmarkFight> results = new ArrayList<>();

        JsonNode encounterNode = responseNode.path("data").path("worldData").path("encounter");
        String bossName = encounterNode.path("name").asText(criteria.getBossName());

        // Parse fight rankings for kill data
        JsonNode fightRankings = encounterNode.path("fightRankings");
        JsonNode rankings = fightRankings.path("rankings");
        if (rankings.isArray()) {
            for (JsonNode ranking : rankings) {
                BenchmarkFight bf = parseBenchmarkRanking(ranking, criteria, bossName);
                if (bf != null && matchesCriteria(bf, criteria)) {
                    results.add(bf);
                }
            }
        }

        log.info("Found {} benchmark kills matching criteria for {}", results.size(), criteria.getBossName());
        return results;
    }

    /**
     * Parse a single ranking node from WCL fight rankings into a BenchmarkFight.
     */
    private BenchmarkFight parseBenchmarkRanking(JsonNode ranking, BenchmarkCriteria criteria, String bossName) {
        try {
            BenchmarkFight bf = new BenchmarkFight();
            bf.setCriteria(criteria);

            String reportCode = ranking.path("report").path("code").asText(null);
            if (reportCode == null) {
                return null;
            }
            bf.setWclReportCode(reportCode);
            bf.setWclFightId(ranking.path("report").path("fightID").asInt(0));
            bf.setBossName(bossName);
            bf.setDurationMs(ranking.path("duration").asLong(0));

            if (ranking.has("bracketData") && !ranking.path("bracketData").isNull()) {
                bf.setAvgIlvl(BigDecimal.valueOf(ranking.path("bracketData").asDouble()));
            } else if (ranking.has("bracket") && !ranking.path("bracket").isNull()) {
                bf.setAvgIlvl(BigDecimal.valueOf(ranking.path("bracket").asDouble()));
            }

            // Parse healer composition from spec rankings if available
            List<String> healerComp = new ArrayList<>();
            JsonNode specNodes = ranking.path("specs");
            if (specNodes.isArray()) {
                for (JsonNode spec : specNodes) {
                    String className = spec.path("class").asText("");
                    String specName = spec.path("spec").asText("");
                    if (!className.isEmpty()) {
                        healerComp.add(className + " " + specName);
                    }
                }
            }
            if (healerComp.isEmpty()) {
                healerComp = List.of("Unknown");
            }
            bf.setHealerComp(healerComp);

            bf.setCooldownTimeline("{}");
            bf.setHealingDistribution("{}");
            bf.setFetchedAt(LocalDateTime.now());

            return bf;
        } catch (Exception e) {
            log.warn("Failed to parse benchmark ranking", e);
            return null;
        }
    }

    /**
     * Check if a BenchmarkFight matches the optional constraints in a BenchmarkCriteria.
     */
    private boolean matchesCriteria(BenchmarkFight bf, BenchmarkCriteria criteria) {
        // Check ilvl range
        if (bf.getAvgIlvl() != null) {
            if (criteria.getIlvlMin() != null && bf.getAvgIlvl().compareTo(criteria.getIlvlMin()) < 0) {
                return false;
            }
            if (criteria.getIlvlMax() != null && bf.getAvgIlvl().compareTo(criteria.getIlvlMax()) > 0) {
                return false;
            }
        }

        // Check kill time range
        if (bf.getDurationMs() != null) {
            if (criteria.getKillTimeMinMs() != null && bf.getDurationMs() < criteria.getKillTimeMinMs()) {
                return false;
            }
            if (criteria.getKillTimeMaxMs() != null && bf.getDurationMs() > criteria.getKillTimeMaxMs()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Map a boss name to its WCL encounter ID.
     * In production this would be driven by a lookup table or config;
     * here we use known encounters from current raid tiers.
     */
    int findEncounterId(String bossName) {
        // Known encounters (Nerub-ar Palace / current tier)
        Map<String, Integer> encounters = Map.ofEntries(
                Map.entry("Queen Ansurek", 2922),
                Map.entry("Broodtwister Ovi'nax", 2919),
                Map.entry("Nexus-Princess Ky'veza", 2920),
                Map.entry("The Silken Court", 2921),
                Map.entry("Rasha'nan", 2918),
                Map.entry("Bloodbound Horror", 2917),
                Map.entry("Sikran", 2898),
                Map.entry("Ulgrax the Devourer", 2902)
        );
        Integer id = encounters.get(bossName);
        if (id != null) {
            return id;
        }
        throw new IllegalArgumentException("Unknown boss name: " + bossName);
    }

    private int mapDifficultyToId(String difficulty) {
        return switch (difficulty) {
            case "LFR" -> 1;
            case "Normal" -> 3;
            case "Heroic" -> 4;
            case "Mythic" -> 5;
            default -> 4; // Default to Heroic
        };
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

    private synchronized void checkRateLimit() {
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
