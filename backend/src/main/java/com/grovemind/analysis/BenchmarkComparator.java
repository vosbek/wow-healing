package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Compares a team's fight against benchmark data to identify deviations
 * in cooldown timing, healing distribution, and generate comparison data
 * for heatmap ghost layers.
 */
@Service
public class BenchmarkComparator {

    private static final long TIMING_DEVIATION_THRESHOLD_MS = 5000;
    private final ObjectMapper objectMapper;

    public BenchmarkComparator() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Compare team fight cooldown usage against benchmark analysis.
     *
     * @param teamCooldowns  cooldown usages from the team's fight
     * @param benchmarkAnalysis  benchmark analysis data (avg cooldown timeline + healing distribution)
     * @return comparison result with deviations
     */
    public ComparisonResult compare(List<CooldownUsage> teamCooldowns,
                                    BenchmarkAnalysis benchmarkAnalysis) {
        if (benchmarkAnalysis == null) {
            return new ComparisonResult(
                    Collections.emptyList(),
                    Collections.emptyMap(),
                    Collections.emptyList());
        }

        // Parse benchmark cooldown timeline
        Map<String, Long> benchmarkTimeline = parseCooldownTimeline(
                benchmarkAnalysis.getAvgCooldownTimeline());

        // Parse benchmark healing distribution
        Map<String, Double> benchmarkDistribution = parseHealingDistribution(
                benchmarkAnalysis.getAvgHealingDistribution());

        // Identify cooldown timing deviations
        List<CooldownDeviation> deviations = findCooldownDeviations(teamCooldowns, benchmarkTimeline);

        // Build ghost layer data for heatmap
        List<GhostLayerEntry> ghostLayerData = buildGhostLayerData(teamCooldowns, benchmarkTimeline);

        return new ComparisonResult(deviations, benchmarkDistribution, ghostLayerData);
    }

    /**
     * Compare team healing distribution against benchmark.
     *
     * @param teamHealingBySpell  map of spell name to total healing amount for the team
     * @param benchmarkAnalysis   benchmark analysis data
     * @return map of spell name to distribution difference (team% - benchmark%)
     */
    public Map<String, Double> compareHealingDistribution(Map<String, Integer> teamHealingBySpell,
                                                           BenchmarkAnalysis benchmarkAnalysis) {
        if (benchmarkAnalysis == null || teamHealingBySpell == null || teamHealingBySpell.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, Double> benchmarkDistribution = parseHealingDistribution(
                benchmarkAnalysis.getAvgHealingDistribution());

        // Calculate team distribution as percentages
        long totalTeamHealing = teamHealingBySpell.values().stream().mapToLong(Integer::longValue).sum();
        if (totalTeamHealing == 0) {
            return Collections.emptyMap();
        }

        Map<String, Double> differences = new LinkedHashMap<>();
        Set<String> allSpells = new HashSet<>();
        allSpells.addAll(teamHealingBySpell.keySet());
        allSpells.addAll(benchmarkDistribution.keySet());

        for (String spell : allSpells) {
            double teamPct = teamHealingBySpell.containsKey(spell)
                    ? (teamHealingBySpell.get(spell) * 100.0 / totalTeamHealing)
                    : 0.0;
            double benchmarkPct = benchmarkDistribution.getOrDefault(spell, 0.0);
            differences.put(spell, teamPct - benchmarkPct);
        }

        return differences;
    }

    private List<CooldownDeviation> findCooldownDeviations(List<CooldownUsage> teamCooldowns,
                                                            Map<String, Long> benchmarkTimeline) {
        if (teamCooldowns == null || benchmarkTimeline.isEmpty()) {
            return Collections.emptyList();
        }

        List<CooldownDeviation> deviations = new ArrayList<>();

        for (CooldownUsage cd : teamCooldowns) {
            Long benchmarkTs = benchmarkTimeline.get(cd.getSpellName());
            if (benchmarkTs != null) {
                long deviation = cd.getTimestampMs() - benchmarkTs;
                if (Math.abs(deviation) > TIMING_DEVIATION_THRESHOLD_MS) {
                    String healerName = cd.getHealer() != null ? cd.getHealer().getCharacterName() : "Unknown";
                    deviations.add(new CooldownDeviation(
                            cd.getSpellName(),
                            healerName,
                            cd.getTimestampMs(),
                            benchmarkTs,
                            deviation
                    ));
                }
            }
        }

        // Also check for benchmark cooldowns that were never used
        Set<String> usedSpells = new HashSet<>();
        if (teamCooldowns != null) {
            for (CooldownUsage cd : teamCooldowns) {
                usedSpells.add(cd.getSpellName());
            }
        }

        for (Map.Entry<String, Long> entry : benchmarkTimeline.entrySet()) {
            if (!usedSpells.contains(entry.getKey())) {
                deviations.add(new CooldownDeviation(
                        entry.getKey(),
                        "N/A",
                        null,
                        entry.getValue(),
                        null
                ));
            }
        }

        return deviations;
    }

    private List<GhostLayerEntry> buildGhostLayerData(List<CooldownUsage> teamCooldowns,
                                                       Map<String, Long> benchmarkTimeline) {
        List<GhostLayerEntry> entries = new ArrayList<>();

        for (Map.Entry<String, Long> entry : benchmarkTimeline.entrySet()) {
            Long teamTs = null;
            if (teamCooldowns != null) {
                for (CooldownUsage cd : teamCooldowns) {
                    if (cd.getSpellName().equals(entry.getKey())) {
                        teamTs = cd.getTimestampMs();
                        break;
                    }
                }
            }
            entries.add(new GhostLayerEntry(
                    entry.getKey(),
                    entry.getValue(),
                    teamTs
            ));
        }

        return entries;
    }

    @SuppressWarnings("unchecked")
    Map<String, Long> parseCooldownTimeline(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<>() {});
            Map<String, Long> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                if (entry.getValue() instanceof Number num) {
                    result.put(entry.getKey(), num.longValue());
                }
            }
            return result;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    @SuppressWarnings("unchecked")
    Map<String, Double> parseHealingDistribution(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<>() {});
            Map<String, Double> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                if (entry.getValue() instanceof Number num) {
                    result.put(entry.getKey(), num.doubleValue());
                }
            }
            return result;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    /**
     * Represents a cooldown timing deviation from benchmark.
     */
    public record CooldownDeviation(
            String spellName,
            String healerName,
            Long actualTimestampMs,
            long benchmarkTimestampMs,
            Long deviationMs
    ) {}

    /**
     * Represents a ghost layer entry for heatmap visualization.
     */
    public record GhostLayerEntry(
            String spellName,
            long benchmarkTimestampMs,
            Long teamTimestampMs
    ) {}

    /**
     * Result of a benchmark comparison.
     */
    public record ComparisonResult(
            List<CooldownDeviation> cooldownDeviations,
            Map<String, Double> benchmarkHealingDistribution,
            List<GhostLayerEntry> ghostLayerData
    ) {}
}
