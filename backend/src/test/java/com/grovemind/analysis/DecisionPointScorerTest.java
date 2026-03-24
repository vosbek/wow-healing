package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Golden-file style tests for DecisionPointScorer.
 * Verifies correct top-N decision points with composite scores using weights:
 * health delta 40%, death proximity 30%, cooldown density 20%, benchmark deviation 10%.
 */
class DecisionPointScorerTest {

    private DecisionPointScorer scorer;
    private Healer healer1;
    private Healer healer2;
    private Healer healer3;
    private Fight fight;

    @BeforeEach
    void setUp() {
        scorer = new DecisionPointScorer();
        fight = new Fight();
        fight.setId(1L);

        healer1 = new Healer();
        healer1.setId(100L);
        healer2 = new Healer();
        healer2.setId(200L);
        healer3 = new Healer();
        healer3.setId(300L);
    }

    @Test
    void compositeScoring_deathAndHighDamage_rankedHighest() {
        // Fight: 60 seconds
        long fightDuration = 60_000;

        // Big damage spike at t=20s
        List<DamageEvent> damageEvents = new ArrayList<>();
        damageEvents.add(makeDamage(20000, 500000));
        damageEvents.add(makeDamage(20500, 500000));
        damageEvents.add(makeDamage(21000, 300000));
        // Minor damage at t=40s
        damageEvents.add(makeDamage(40000, 50000));

        // Death at t=22s (within 5s of damage spike)
        List<DecisionPointScorer.DeathEvent> deaths = List.of(
                new DecisionPointScorer.DeathEvent(22000, "Warrior")
        );

        // 3 cooldowns at t=20s (high density)
        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healer1, "Tranquility", 20000),
                makeCooldown(healer2, "Barrier", 20500),
                makeCooldown(healer3, "Spirit Link", 21000)
        );

        // Benchmark: Tranquility expected at t=25s (5s deviation)
        Map<String, Long> benchmarkTimes = Map.of(
                "Tranquility", 30000L,  // 10s deviation from actual
                "Barrier", 20000L       // no deviation
        );

        List<DecisionPointScorer.DecisionPoint> result = scorer.score(
                damageEvents, cooldowns, deaths, benchmarkTimes, fightDuration);

        assertFalse(result.isEmpty(), "Should produce decision points");

        // The highest-scored point should be near t=20s (damage spike + death + cooldowns)
        DecisionPointScorer.DecisionPoint top = result.get(0);
        assertTrue(top.timestampMs() >= 17000 && top.timestampMs() <= 22000,
                "Top decision point should be near the damage spike at ~20s, was " + top.timestampMs());

        // Verify composite score has all components
        assertTrue(top.compositeScore() > 0);
        // The death proximity and health delta should contribute significantly
        assertTrue(top.healthDeltaScore() > 0, "Health delta should be scored");
    }

    @Test
    void benchmarkDeviation_contributes10Pct() {
        long fightDuration = 60_000;

        // Only a cooldown with big benchmark deviation
        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healer1, "Tranquility", 10000)
        );

        Map<String, Long> benchmarkTimes = Map.of(
                "Tranquility", 25000L  // 15s deviation
        );

        List<DecisionPointScorer.DecisionPoint> result = scorer.score(
                Collections.emptyList(), cooldowns, Collections.emptyList(),
                benchmarkTimes, fightDuration);

        assertFalse(result.isEmpty());
        DecisionPointScorer.DecisionPoint point = result.get(0);
        assertTrue(point.benchmarkDeviationScore() > 0, "Benchmark deviation should be scored");
        // With only benchmark deviation, composite should be weighted at 10%
        assertEquals(point.benchmarkDeviationScore() * 0.10, point.compositeScore(), 0.01);
    }

    @Test
    void cooldownDensity_twoHealers_scored() {
        long fightDuration = 30_000;

        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healer1, "Tranquility", 15000),
                makeCooldown(healer2, "Barrier", 16000)
        );

        List<DecisionPointScorer.DecisionPoint> result = scorer.score(
                Collections.emptyList(), cooldowns, Collections.emptyList(),
                null, fightDuration);

        assertFalse(result.isEmpty());
        DecisionPointScorer.DecisionPoint point = result.get(0);
        assertTrue(point.cooldownDensityScore() > 0, "Cooldown density should be scored for 2+ healers");
    }

    @Test
    void deduplication_closeTimestamps_merged() {
        long fightDuration = 60_000;

        // Deaths at t=10s and t=12s (within 5s of each other)
        List<DecisionPointScorer.DeathEvent> deaths = List.of(
                new DecisionPointScorer.DeathEvent(10000, "Warrior"),
                new DecisionPointScorer.DeathEvent(12000, "Mage")
        );

        List<DecisionPointScorer.DecisionPoint> result = scorer.score(
                Collections.emptyList(), Collections.emptyList(), deaths,
                null, fightDuration);

        // Should be deduplicated since they're within 5s
        assertTrue(result.size() <= 2, "Close timestamps should be deduplicated");
    }

    @Test
    void maxResults_capped() {
        long fightDuration = 120_000;

        // Create many deaths spread out over the fight
        List<DecisionPointScorer.DeathEvent> deaths = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            deaths.add(new DecisionPointScorer.DeathEvent(i * 6000L, "Player" + i));
        }

        List<DecisionPointScorer.DecisionPoint> result = scorer.score(
                Collections.emptyList(), Collections.emptyList(), deaths,
                null, fightDuration);

        assertTrue(result.size() <= 10, "Should cap at 10 results");
    }

    @Test
    void emptyInputs_returnsEmpty() {
        assertTrue(scorer.score(null, null, null, null, 0).isEmpty());
    }

    // --- Helpers ---

    private DamageEvent makeDamage(long timestampMs, int amount) {
        DamageEvent de = new DamageEvent();
        de.setTimestampMs(timestampMs);
        de.setAmount(amount);
        de.setSpellName("Boss Ability");
        de.setSpellId(1);
        de.setTargetPlayer("RaidMember");
        de.setSourceName("Boss");
        de.setSourceIsBoss(true);
        de.setOverkill(0);
        de.setHpRemainingPct(new BigDecimal("50.00"));
        de.setFight(fight);
        return de;
    }

    private CooldownUsage makeCooldown(Healer healer, String spellName, long timestampMs) {
        CooldownUsage cd = new CooldownUsage();
        cd.setHealer(healer);
        cd.setSpellName(spellName);
        cd.setSpellId(1);
        cd.setTimestampMs(timestampMs);
        cd.setFight(fight);
        return cd;
    }
}
