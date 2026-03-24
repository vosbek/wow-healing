package com.grovemind.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grovemind.analysis.*;
import com.grovemind.api.dto.*;
import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/fights/{fightId}")
public class AnalysisController {

    private static final long HEATMAP_BUCKET_MS = 1000; // 1-second buckets

    private final FightRepository fightRepository;
    private final HealingEventRepository healingEventRepository;
    private final DamageEventRepository damageEventRepository;
    private final CooldownUsageRepository cooldownUsageRepository;
    private final OverlapEventRepository overlapEventRepository;
    private final GapEventRepository gapEventRepository;
    private final HealerRepository healerRepository;
    private final HealerProfileRepository healerProfileRepository;
    private final OverlapDetector overlapDetector;
    private final GapDetector gapDetector;
    private final DecisionPointScorer decisionPointScorer;
    private final PullTrendService pullTrendService;
    private final ObjectMapper objectMapper;

    public AnalysisController(FightRepository fightRepository,
                              HealingEventRepository healingEventRepository,
                              DamageEventRepository damageEventRepository,
                              CooldownUsageRepository cooldownUsageRepository,
                              OverlapEventRepository overlapEventRepository,
                              GapEventRepository gapEventRepository,
                              HealerRepository healerRepository,
                              HealerProfileRepository healerProfileRepository,
                              OverlapDetector overlapDetector,
                              GapDetector gapDetector,
                              DecisionPointScorer decisionPointScorer,
                              PullTrendService pullTrendService,
                              ObjectMapper objectMapper) {
        this.fightRepository = fightRepository;
        this.healingEventRepository = healingEventRepository;
        this.damageEventRepository = damageEventRepository;
        this.cooldownUsageRepository = cooldownUsageRepository;
        this.overlapEventRepository = overlapEventRepository;
        this.gapEventRepository = gapEventRepository;
        this.healerRepository = healerRepository;
        this.healerProfileRepository = healerProfileRepository;
        this.overlapDetector = overlapDetector;
        this.gapDetector = gapDetector;
        this.decisionPointScorer = decisionPointScorer;
        this.pullTrendService = pullTrendService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/heatmap")
    public HeatmapDataDto getHeatmap(@PathVariable Long fightId,
                                     @RequestParam(required = false) Long compareTo) {
        Fight fight = findFight(fightId);
        List<HealingEvent> healingEvents = healingEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<DamageEvent> damageEvents = damageEventRepository.findByFightIdAndSourceIsBossTrue(fightId);
        List<OverlapEvent> overlaps = overlapEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<GapEvent> gaps = gapEventRepository.findByFightIdOrderByTimestampMs(fightId);

        // Build heatmap lanes per healer
        Map<Long, List<HealingEvent>> byHealer = healingEvents.stream()
                .filter(he -> he.getHealer() != null)
                .collect(Collectors.groupingBy(he -> he.getHealer().getId()));

        List<HeatmapLaneDto> lanes = new ArrayList<>();
        for (var entry : byHealer.entrySet()) {
            Healer healer = entry.getValue().get(0).getHealer();
            List<HeatmapPointDto> dataPoints = buildHeatmapPoints(
                    entry.getValue(), fight.getDurationMs(), overlaps, gaps);
            lanes.add(new HeatmapLaneDto(
                    healer.getId(),
                    healer.getCharacterName(),
                    healer.getSpecName(),
                    dataPoints));
        }

        // Build boss events
        List<BossEventDto> bossEvents = damageEvents.stream()
                .map(de -> new BossEventDto(de.getTimestampMs(), de.getSpellName(), de.getAmount()))
                .toList();

        // Parse phase markers from fight data
        List<PhaseMarkerDto> phaseMarkers = parsePhaseMarkers(fight.getPhaseTimings());

        // Build comparison baseline if requested
        List<HeatmapLaneDto> benchmarkBaseline = null;
        if (compareTo != null) {
            Fight compFight = findFight(compareTo);
            List<HealingEvent> compHealingEvents = healingEventRepository.findByFightIdOrderByTimestampMs(compareTo);
            List<OverlapEvent> compOverlaps = overlapEventRepository.findByFightIdOrderByTimestampMs(compareTo);
            List<GapEvent> compGaps = gapEventRepository.findByFightIdOrderByTimestampMs(compareTo);

            Map<Long, List<HealingEvent>> compByHealer = compHealingEvents.stream()
                    .filter(he -> he.getHealer() != null)
                    .collect(Collectors.groupingBy(he -> he.getHealer().getId()));

            benchmarkBaseline = new ArrayList<>();
            for (var entry : compByHealer.entrySet()) {
                Healer healer = entry.getValue().get(0).getHealer();
                List<HeatmapPointDto> dataPoints = buildHeatmapPoints(
                        entry.getValue(), compFight.getDurationMs(), compOverlaps, compGaps);
                benchmarkBaseline.add(new HeatmapLaneDto(
                        healer.getId(),
                        healer.getCharacterName(),
                        healer.getSpecName(),
                        dataPoints));
            }
        }

        return new HeatmapDataDto(fightId, fight.getDurationMs(), lanes, bossEvents, phaseMarkers, benchmarkBaseline);
    }

    @GetMapping("/decision-points")
    public List<DecisionPointDto> getDecisionPoints(@PathVariable Long fightId) {
        Fight fight = findFight(fightId);
        List<DamageEvent> damageEvents = damageEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<CooldownUsage> cooldownUsages = cooldownUsageRepository.findByFightIdOrderByTimestampMs(fightId);
        List<OverlapEvent> overlaps = overlapEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<GapEvent> gaps = gapEventRepository.findByFightIdOrderByTimestampMs(fightId);

        // Build death events from damage events where overkill > 0 or hp = 0
        List<DecisionPointScorer.DeathEvent> deaths = damageEvents.stream()
                .filter(de -> (de.getOverkill() != null && de.getOverkill() > 0)
                        || (de.getHpRemainingPct() != null
                            && de.getHpRemainingPct().compareTo(java.math.BigDecimal.ZERO) == 0))
                .map(de -> new DecisionPointScorer.DeathEvent(de.getTimestampMs(), de.getTargetPlayer()))
                .toList();

        List<DecisionPointScorer.DecisionPoint> scored = decisionPointScorer.score(
                damageEvents, cooldownUsages, deaths, null, fight.getDurationMs());

        // Determine pull trends for persistence check
        List<PullTrendService.TrendEntry> trends = pullTrendService.analyzeTrends(fight);

        // Convert to DTOs
        long idCounter = 1;
        List<DecisionPointDto> result = new ArrayList<>();
        for (DecisionPointScorer.DecisionPoint dp : scored) {
            // Collect healer actions around this decision point
            List<HealerActionDto> healerActions = cooldownUsages.stream()
                    .filter(cd -> Math.abs(cd.getTimestampMs() - dp.timestampMs()) <= 5000)
                    .map(cd -> new HealerActionDto(
                            cd.getHealer() != null ? cd.getHealer().getCharacterName() : "Unknown",
                            cd.getHealer() != null ? cd.getHealer().getSpecName() : "Unknown",
                            "cooldown",
                            cd.getSpellName()))
                    .toList();

            // Check if this timestamp has an overlap or gap
            boolean overlapDetected = overlaps.stream()
                    .anyMatch(o -> Math.abs(o.getTimestampMs() - dp.timestampMs()) <= 5000);
            boolean gapDetected = gaps.stream()
                    .anyMatch(g -> Math.abs(g.getTimestampMs() - dp.timestampMs()) <= 5000);

            // Check if persistent across pulls
            boolean persistent = trends.stream()
                    .anyMatch(t -> Math.abs(t.timestampMs() - dp.timestampMs()) <= 5000
                            && t.trend() == PullTrendService.Trend.STABLE);

            // Build description
            String description = buildDecisionPointDescription(dp, overlapDetected, gapDetected);

            result.add(new DecisionPointDto(
                    idCounter++,
                    dp.timestampMs(),
                    dp.compositeScore(),
                    dp.healthDeltaScore(),
                    description,
                    healerActions,
                    null,
                    overlapDetected,
                    gapDetected,
                    persistent));
        }

        return result;
    }

    @GetMapping("/report")
    public GapOverlapReportDto getReport(@PathVariable Long fightId) {
        Fight fight = findFight(fightId);

        // Run analysis on demand
        List<DamageEvent> damageEvents = damageEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<HealingEvent> healingEvents = healingEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<CooldownUsage> cooldownUsages = cooldownUsageRepository.findByFightIdOrderByTimestampMs(fightId);

        // Check if we have cached overlap/gap events
        List<OverlapEvent> overlaps = overlapEventRepository.findByFightIdOrderByTimestampMs(fightId);
        List<GapEvent> gaps = gapEventRepository.findByFightIdOrderByTimestampMs(fightId);

        // If no cached results, run detectors and save
        if (overlaps.isEmpty() && gaps.isEmpty() && !damageEvents.isEmpty()) {
            // Estimate raid max HP for overlap detection (sum of max damage taken as proxy)
            long raidMaxHp = damageEvents.stream()
                    .mapToLong(de -> (long) de.getAmount())
                    .sum();
            // Use a reasonable default if we can't estimate
            if (raidMaxHp < 1_000_000) {
                raidMaxHp = 20_000_000; // ~20 players * 1M HP
            }

            overlaps = overlapDetector.detect(damageEvents, healingEvents, cooldownUsages, raidMaxHp, fight);
            overlapEventRepository.saveAll(overlaps);

            gaps = gapDetector.detect(damageEvents, healingEvents, fight);
            gapEventRepository.saveAll(gaps);
        }

        // Get pull trends
        List<PullTrendService.TrendEntry> trends = pullTrendService.analyzeTrends(fight);

        // Build overlap items with healer name resolution
        List<OverlapItemDto> overlapItems = overlaps.stream().map(o -> {
            List<String> healerNames = resolveHealerNames(o.getHealerIds());
            String pullTrend = findTrendForTimestamp(trends, "overlap", o.getTimestampMs());
            return new OverlapItemDto(
                    o.getTimestampMs(),
                    o.getDamageEventDescription(),
                    healerNames,
                    o.getCooldownsUsed(),
                    o.getWastedHealing(),
                    pullTrend);
        }).toList();

        // Build gap items
        List<GapItemDto> gapItems = gaps.stream().map(g -> {
            String pullTrend = findTrendForTimestamp(trends, "gap", g.getTimestampMs());
            return new GapItemDto(
                    g.getTimestampMs(),
                    g.getTargetPlayer(),
                    g.getSeverity().name(),
                    g.getResultedInDeath(),
                    buildGapDescription(g),
                    pullTrend);
        }).toList();

        // Build healer opportunities from profiles
        List<HealerProfile> profiles = healerProfileRepository.findByFightId(fightId);
        List<HealerOpportunitiesDto> healerOpportunities = profiles.stream().map(p -> {
            List<String> positives = parseJsonStringList(p.getPositives());
            List<String> opportunities = parseJsonStringList(p.getOpportunities());
            return new HealerOpportunitiesDto(
                    p.getHealer().getCharacterName(),
                    p.getHealer().getSpecName(),
                    positives,
                    opportunities);
        }).toList();

        return new GapOverlapReportDto(fightId, overlapItems, gapItems, healerOpportunities);
    }

    // --- Private helpers ---

    private Fight findFight(Long fightId) {
        return fightRepository.findById(fightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fight not found"));
    }

    private List<HeatmapPointDto> buildHeatmapPoints(List<HealingEvent> events,
                                                      long durationMs,
                                                      List<OverlapEvent> overlaps,
                                                      List<GapEvent> gaps) {
        long bucketCount = Math.max(1, durationMs / HEATMAP_BUCKET_MS);
        List<HeatmapPointDto> points = new ArrayList<>();

        for (long bucket = 0; bucket < bucketCount; bucket++) {
            long bucketStart = bucket * HEATMAP_BUCKET_MS;
            long bucketEnd = bucketStart + HEATMAP_BUCKET_MS;

            // Sum healing in this bucket
            double totalHealing = 0;
            for (HealingEvent he : events) {
                if (he.getTimestampMs() >= bucketStart && he.getTimestampMs() < bucketEnd) {
                    totalHealing += he.getAmount();
                }
            }

            boolean isOverlap = overlaps.stream()
                    .anyMatch(o -> Math.abs(o.getTimestampMs() - bucketStart) <= HEATMAP_BUCKET_MS);

            boolean isGap = gaps.stream()
                    .anyMatch(g -> Math.abs(g.getTimestampMs() - bucketStart) <= HEATMAP_BUCKET_MS);

            points.add(new HeatmapPointDto(bucketStart, totalHealing, isOverlap, isGap));
        }

        // Normalize healing pressure to 0-1 range
        double maxHealing = points.stream()
                .mapToDouble(HeatmapPointDto::healingPressure)
                .max()
                .orElse(1.0);
        if (maxHealing > 0) {
            points = points.stream()
                    .map(p -> new HeatmapPointDto(p.timestampMs(),
                            p.healingPressure() / maxHealing,
                            p.isOverlap(),
                            p.isGap()))
                    .toList();
        }

        return points;
    }

    private List<PhaseMarkerDto> parsePhaseMarkers(String phaseTimingsJson) {
        if (phaseTimingsJson == null || phaseTimingsJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(phaseTimingsJson, new TypeReference<>() {});
            List<PhaseMarkerDto> markers = new ArrayList<>();
            for (var entry : parsed.entrySet()) {
                if (entry.getValue() instanceof Number num) {
                    markers.add(new PhaseMarkerDto(num.longValue(), entry.getKey()));
                }
            }
            markers.sort(Comparator.comparingLong(PhaseMarkerDto::timestampMs));
            return markers;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> resolveHealerNames(List<Long> healerIds) {
        if (healerIds == null || healerIds.isEmpty()) {
            return Collections.emptyList();
        }
        return healerIds.stream()
                .map(id -> healerRepository.findById(id)
                        .map(Healer::getCharacterName)
                        .orElse("Unknown #" + id))
                .toList();
    }

    private String findTrendForTimestamp(List<PullTrendService.TrendEntry> trends,
                                         String eventType, long timestampMs) {
        return trends.stream()
                .filter(t -> t.eventType().equals(eventType)
                        && Math.abs(t.timestampMs() - timestampMs) <= 5000)
                .map(t -> t.trend().name())
                .findFirst()
                .orElse("NEW");
    }

    private String buildDecisionPointDescription(DecisionPointScorer.DecisionPoint dp,
                                                  boolean overlapDetected, boolean gapDetected) {
        List<String> parts = new ArrayList<>();
        if (dp.healthDeltaScore() > 0.5) {
            parts.add("Major raid damage spike");
        }
        if (dp.deathProximityScore() > 0.5) {
            parts.add("Near player death");
        }
        if (dp.cooldownDensityScore() > 0) {
            parts.add("Multiple cooldowns used");
        }
        if (overlapDetected) {
            parts.add("Cooldown overlap detected");
        }
        if (gapDetected) {
            parts.add("Healing gap detected");
        }
        return parts.isEmpty() ? "Decision point at " + dp.timestampMs() + "ms" : String.join("; ", parts);
    }

    private String buildGapDescription(GapEvent gap) {
        String desc = gap.getTargetPlayer() + " dropped to " + gap.getHpPercentageLow() + "% HP";
        if (gap.getResultedInDeath()) {
            desc += " and died";
        }
        if (gap.getResponseDelayMs() != null) {
            desc += " (response delay: " + gap.getResponseDelayMs() + "ms)";
        }
        return desc;
    }

    private List<String> parseJsonStringList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
