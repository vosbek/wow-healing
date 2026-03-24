package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for BenchmarkComparator.
 * Given team fight + benchmark data, verifies correct identification of:
 * - Cooldown timing deviations >5s
 * - Healing distribution differences
 * - Comparison data for heatmap ghost layers
 */
class BenchmarkComparatorTest {

    private BenchmarkComparator comparator;
    private Healer healerDruid;
    private Healer healerPriest;
    private Fight fight;

    @BeforeEach
    void setUp() {
        comparator = new BenchmarkComparator();
        fight = new Fight();
        fight.setId(1L);

        healerDruid = new Healer();
        healerDruid.setId(100L);
        healerDruid.setCharacterName("Treebeard");

        healerPriest = new Healer();
        healerPriest.setId(200L);
        healerPriest.setCharacterName("Lightbringer");
    }

    @Test
    void cooldownTimingDeviations_greaterThan5s_detected() {
        List<CooldownUsage> teamCooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 10000),   // 10s actual
                makeCooldown(healerPriest, "Barrier", 30000)       // 30s actual
        );

        BenchmarkAnalysis benchmark = makeBenchmark(
                "{\"Tranquility\": 20000, \"Barrier\": 28000}",    // Benchmark: 20s and 28s
                "{}"
        );

        BenchmarkComparator.ComparisonResult result = comparator.compare(teamCooldowns, benchmark);

        assertFalse(result.cooldownDeviations().isEmpty());

        // Tranquility: 10s vs 20s = -10s deviation (> 5s threshold)
        Optional<BenchmarkComparator.CooldownDeviation> tranqDev = result.cooldownDeviations().stream()
                .filter(d -> "Tranquility".equals(d.spellName()) && d.deviationMs() != null)
                .findFirst();
        assertTrue(tranqDev.isPresent(), "Should detect Tranquility timing deviation");
        assertEquals(-10000L, tranqDev.get().deviationMs());

        // Barrier: 30s vs 28s = 2s deviation (< 5s threshold, not detected)
        Optional<BenchmarkComparator.CooldownDeviation> barrierDev = result.cooldownDeviations().stream()
                .filter(d -> "Barrier".equals(d.spellName()) && d.deviationMs() != null)
                .findFirst();
        assertTrue(barrierDev.isEmpty(), "Barrier deviation <5s should not be flagged");
    }

    @Test
    void missingCooldown_detectedAsDeviation() {
        // Team didn't use Spirit Link, but benchmark expects it
        List<CooldownUsage> teamCooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 15000)
        );

        BenchmarkAnalysis benchmark = makeBenchmark(
                "{\"Tranquility\": 15000, \"Spirit Link Totem\": 25000}",
                "{}"
        );

        BenchmarkComparator.ComparisonResult result = comparator.compare(teamCooldowns, benchmark);

        Optional<BenchmarkComparator.CooldownDeviation> missing = result.cooldownDeviations().stream()
                .filter(d -> "Spirit Link Totem".equals(d.spellName()))
                .findFirst();
        assertTrue(missing.isPresent(), "Should detect missing cooldown");
        assertNull(missing.get().actualTimestampMs(), "Missing cooldown should have null actual timestamp");
    }

    @Test
    void healingDistribution_differencesCalculated() {
        Map<String, Integer> teamHealing = new LinkedHashMap<>();
        teamHealing.put("Rejuvenation", 500000);   // 50% of total
        teamHealing.put("Wild Growth", 300000);     // 30%
        teamHealing.put("Regrowth", 200000);        // 20%

        BenchmarkAnalysis benchmark = makeBenchmark(
                "{}",
                "{\"Rejuvenation\": 40.0, \"Wild Growth\": 35.0, \"Regrowth\": 25.0}"
        );

        Map<String, Double> diffs = comparator.compareHealingDistribution(teamHealing, benchmark);

        assertFalse(diffs.isEmpty());
        // Rejuvenation: 50% - 40% = +10
        assertEquals(10.0, diffs.get("Rejuvenation"), 0.1);
        // Wild Growth: 30% - 35% = -5
        assertEquals(-5.0, diffs.get("Wild Growth"), 0.1);
        // Regrowth: 20% - 25% = -5
        assertEquals(-5.0, diffs.get("Regrowth"), 0.1);
    }

    @Test
    void ghostLayerData_containsBenchmarkAndTeamTimestamps() {
        List<CooldownUsage> teamCooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 12000)
        );

        BenchmarkAnalysis benchmark = makeBenchmark(
                "{\"Tranquility\": 15000, \"Barrier\": 20000}",
                "{}"
        );

        BenchmarkComparator.ComparisonResult result = comparator.compare(teamCooldowns, benchmark);

        List<BenchmarkComparator.GhostLayerEntry> ghostData = result.ghostLayerData();
        assertEquals(2, ghostData.size());

        Optional<BenchmarkComparator.GhostLayerEntry> tranqEntry = ghostData.stream()
                .filter(e -> "Tranquility".equals(e.spellName()))
                .findFirst();
        assertTrue(tranqEntry.isPresent());
        assertEquals(15000L, tranqEntry.get().benchmarkTimestampMs());
        assertEquals(12000L, tranqEntry.get().teamTimestampMs());

        Optional<BenchmarkComparator.GhostLayerEntry> barrierEntry = ghostData.stream()
                .filter(e -> "Barrier".equals(e.spellName()))
                .findFirst();
        assertTrue(barrierEntry.isPresent());
        assertEquals(20000L, barrierEntry.get().benchmarkTimestampMs());
        assertNull(barrierEntry.get().teamTimestampMs(), "Unused cooldown should have null team timestamp");
    }

    @Test
    void nullBenchmark_returnsEmptyResult() {
        BenchmarkComparator.ComparisonResult result = comparator.compare(
                Collections.emptyList(), null);
        assertTrue(result.cooldownDeviations().isEmpty());
        assertTrue(result.ghostLayerData().isEmpty());
    }

    // --- Helpers ---

    private CooldownUsage makeCooldown(Healer healer, String spellName, long timestampMs) {
        CooldownUsage cd = new CooldownUsage();
        cd.setHealer(healer);
        cd.setSpellName(spellName);
        cd.setSpellId(1);
        cd.setTimestampMs(timestampMs);
        cd.setFight(fight);
        return cd;
    }

    private BenchmarkAnalysis makeBenchmark(String cooldownTimeline, String healingDistribution) {
        BenchmarkAnalysis ba = new BenchmarkAnalysis();
        ba.setId(1L);
        ba.setAvgCooldownTimeline(cooldownTimeline);
        ba.setAvgHealingDistribution(healingDistribution);
        ba.setSampleSize(50);
        return ba;
    }
}
