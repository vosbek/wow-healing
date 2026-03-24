package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Golden-file style tests for OverlapDetector.
 * Test data is constructed programmatically to represent known scenarios.
 */
class OverlapDetectorTest {

    private OverlapDetector detector;
    private Fight fight;
    private Healer healerDruid;
    private Healer healerPriest;

    // Raid of 20 players, each with ~1,000,000 HP = 20M total
    private static final long RAID_MAX_HP = 20_000_000;

    @BeforeEach
    void setUp() {
        detector = new OverlapDetector();
        fight = new Fight();
        fight.setId(1L);

        healerDruid = new Healer();
        healerDruid.setId(100L);
        healerDruid.setCharacterName("Treebeard");
        healerDruid.setClassName("Druid");
        healerDruid.setSpecName("Restoration");

        healerPriest = new Healer();
        healerPriest.setId(200L);
        healerPriest.setCharacterName("Lightbringer");
        healerPriest.setClassName("Priest");
        healerPriest.setSpecName("Discipline");
    }

    /**
     * Clear overlap: Tranquility + Power Word: Barrier fired within 2 seconds
     * of same damage spike -> detected
     */
    @Test
    void clearOverlap_tranqAndBarrier_withinTwoSeconds_detected() {
        // Damage spike at t=10000ms: 7M damage (35% of raid HP, above 30% threshold)
        List<DamageEvent> damageEvents = List.of(
                makeDamage(10000, "Breath of Fire", 3_500_000),
                makeDamage(10500, "Breath of Fire", 3_500_000)
        );

        // Druid casts Tranquility at t=10500 (0.5s after spike start)
        // Priest casts Barrier at t=11500 (1.5s after spike start, within 2s)
        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 10500),
                makeCooldown(healerPriest, "Power Word: Barrier", 11500)
        );

        // Healing events with overheal from redundant cooldown
        List<HealingEvent> healingEvents = List.of(
                makeHealingEvent(healerDruid, "Tranquility", EventType.direct_heal, 10600, 500000, 200000, true),
                makeHealingEvent(healerPriest, "Power Word: Barrier", EventType.absorb_apply, 11500, 400000, 300000, true)
        );

        List<OverlapEvent> result = detector.detect(damageEvents, healingEvents, cooldowns, RAID_MAX_HP, fight);

        assertFalse(result.isEmpty(), "Should detect at least one overlap");
        OverlapEvent overlap = result.get(0);
        assertEquals(2, overlap.getHealerIds().size(), "Should have 2 healers involved");
        assertTrue(overlap.getHealerIds().containsAll(List.of(100L, 200L)));
        assertTrue(overlap.getCooldownsUsed().contains("Tranquility"));
        assertTrue(overlap.getCooldownsUsed().contains("Power Word: Barrier"));
        assertTrue(overlap.getOverhealTotal() > 0, "Should have overheal recorded");
    }

    /**
     * No overlap: Only one cooldown used -> not detected
     */
    @Test
    void noOverlap_singleCooldown_notDetected() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage(10000, "Shadowflame Breath", 3_500_000),
                makeDamage(10500, "Shadowflame Breath", 3_500_000)
        );

        // Only one healer responds
        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 10500)
        );

        List<HealingEvent> healingEvents = List.of(
                makeHealingEvent(healerDruid, "Tranquility", EventType.direct_heal, 10600, 500000, 0, true)
        );

        List<OverlapEvent> result = detector.detect(damageEvents, healingEvents, cooldowns, RAID_MAX_HP, fight);

        assertTrue(result.isEmpty(), "Should not detect overlap with single cooldown");
    }

    /**
     * Absorb overlap: Disc Barrier (absorb_apply before damage) + Tranq (direct heal after damage)
     * -> detected
     */
    @Test
    void absorbOverlap_barrierAndTranq_detected() {
        // Priest applies Barrier BEFORE the damage spike
        // Druid casts Tranquility AFTER the damage spike
        List<DamageEvent> damageEvents = List.of(
                makeDamage(10000, "Massive AoE", 4_000_000),
                makeDamage(10200, "Massive AoE", 3_000_000)
        );

        // Barrier applied at t=8500 (1.5s before damage), Tranq at t=11000 (1s after)
        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 11000)
        );

        // The absorb_apply counts as a cooldown response too
        List<HealingEvent> healingEvents = List.of(
                makeHealingEvent(healerPriest, "Power Word: Barrier", EventType.absorb_apply, 8500, 600000, 200000, true),
                makeHealingEvent(healerDruid, "Tranquility", EventType.direct_heal, 11100, 500000, 250000, true)
        );

        List<OverlapEvent> result = detector.detect(damageEvents, healingEvents, cooldowns, RAID_MAX_HP, fight);

        assertFalse(result.isEmpty(), "Should detect absorb overlap");
        OverlapEvent overlap = result.get(0);
        assertEquals(2, overlap.getHealerIds().size());
        assertTrue(overlap.getHealerIds().contains(100L), "Druid should be included");
        assertTrue(overlap.getHealerIds().contains(200L), "Priest should be included");
    }

    /**
     * Below threshold: Damage spike < 30% raid HP -> no overlap analysis triggered
     */
    @Test
    void belowThreshold_smallDamage_noOverlapAnalysis() {
        // Only 4M damage = 20% of raid HP, below 30% threshold
        List<DamageEvent> damageEvents = List.of(
                makeDamage(10000, "Minor AoE", 2_000_000),
                makeDamage(10500, "Minor AoE", 2_000_000)
        );

        List<CooldownUsage> cooldowns = List.of(
                makeCooldown(healerDruid, "Tranquility", 10500),
                makeCooldown(healerPriest, "Power Word: Barrier", 11000)
        );

        List<HealingEvent> healingEvents = List.of(
                makeHealingEvent(healerDruid, "Tranquility", EventType.direct_heal, 10600, 500000, 400000, true),
                makeHealingEvent(healerPriest, "Power Word: Barrier", EventType.absorb_apply, 11000, 400000, 350000, true)
        );

        List<OverlapEvent> result = detector.detect(damageEvents, healingEvents, cooldowns, RAID_MAX_HP, fight);

        assertTrue(result.isEmpty(), "Should not detect overlap when damage is below threshold");
    }

    @Test
    void emptyInputs_returnsEmpty() {
        assertTrue(detector.detect(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), RAID_MAX_HP, fight).isEmpty());
        assertTrue(detector.detect(null, null, null, RAID_MAX_HP, fight).isEmpty());
    }

    // --- Helper methods ---

    private DamageEvent makeDamage(long timestampMs, String spellName, int amount) {
        DamageEvent de = new DamageEvent();
        de.setTimestampMs(timestampMs);
        de.setSpellName(spellName);
        de.setSpellId(1);
        de.setAmount(amount);
        de.setOverkill(0);
        de.setTargetPlayer("RaidMember");
        de.setSourceName("Boss");
        de.setSourceIsBoss(true);
        de.setHpRemainingPct(new BigDecimal("60.00"));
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

    private HealingEvent makeHealingEvent(Healer healer, String spellName, EventType eventType,
                                           long timestampMs, int amount, int overheal, boolean isCooldown) {
        HealingEvent he = new HealingEvent();
        he.setHealer(healer);
        he.setSpellName(spellName);
        he.setSpellId(1);
        he.setEventType(eventType);
        he.setTimestampMs(timestampMs);
        he.setAmount(amount);
        he.setOverheal(overheal);
        he.setIsCooldown(isCooldown);
        he.setTargetPlayer("RaidMember");
        he.setFight(fight);
        return he;
    }
}
