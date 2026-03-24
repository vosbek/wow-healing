package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Golden-file style tests for GapDetector.
 */
class GapDetectorTest {

    private GapDetector detector;
    private Fight fight;
    private Healer healerDruid;

    @BeforeEach
    void setUp() {
        detector = new GapDetector();
        fight = new Fight();
        fight.setId(1L);

        healerDruid = new Healer();
        healerDruid.setId(100L);
        healerDruid.setCharacterName("Treebeard");
        healerDruid.setClassName("Druid");
        healerDruid.setSpecName("Restoration");
    }

    /**
     * Clear gap: Player drops to 30% HP, no heal within 3 seconds -> gap, severity SUB_40
     */
    @Test
    void clearGap_playerDropsTo30Pct_noHealIn3Seconds_gapDetected() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Tankbuster", 10000, "Warrior", new BigDecimal("30.00"))
        );

        // No healing events within 3 seconds
        List<HealingEvent> healingEvents = List.of(
                makeHeal(healerDruid, "Rejuvenation", EventType.hot_tick, 10500, "Warrior", 5000)
        );

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertEquals(1, result.size());
        GapEvent gap = result.get(0);
        assertEquals("Warrior", gap.getTargetPlayer());
        assertEquals(GapSeverity.SUB_40, gap.getSeverity());
        assertFalse(gap.getResultedInDeath());
        assertEquals(new BigDecimal("30.00"), gap.getHpPercentageLow());
    }

    /**
     * Gap with death: Player drops to 15% then dies -> gap, severity DEATH
     */
    @Test
    void gapWithDeath_playerDropsAndDies_deathSeverity() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Shadow Strike", 10000, "Mage", new BigDecimal("15.00")),
                makeDamageWithOverkill("Shadow Strike", 10200, "Mage", BigDecimal.ZERO, 50000)
        );

        // No intentional heals
        List<HealingEvent> healingEvents = Collections.emptyList();

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertFalse(result.isEmpty());
        GapEvent gap = result.get(0);
        assertEquals("Mage", gap.getTargetPlayer());
        assertEquals(GapSeverity.DEATH, gap.getSeverity());
        assertTrue(gap.getResultedInDeath());
    }

    /**
     * No gap: Player drops to 35% but healer responds with direct heal in 1.5s -> not a gap
     */
    @Test
    void noGap_playerDropsBut_directHealWithin1_5Seconds_noGap() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Cleave", 10000, "Warrior", new BigDecimal("35.00"))
        );

        // Direct heal within 1.5s
        List<HealingEvent> healingEvents = List.of(
                makeHeal(healerDruid, "Regrowth", EventType.direct_heal, 11500, "Warrior", 200000)
        );

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertTrue(result.isEmpty(), "Should not detect gap when healer responds promptly");
    }

    /**
     * HoT tick coverage: Player drops to 38% but ONLY existing HoT ticks healing
     * -> IS a gap (hot_tick alone is passive, not intentional)
     */
    @Test
    void hotTickOnly_isPassive_gapDetected() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Slam", 10000, "Rogue", new BigDecimal("38.00"))
        );

        // Only hot_tick events, no new casts
        List<HealingEvent> healingEvents = List.of(
                makeHeal(healerDruid, "Rejuvenation", EventType.hot_tick, 11000, "Rogue", 15000),
                makeHeal(healerDruid, "Rejuvenation", EventType.hot_tick, 12000, "Rogue", 15000),
                makeHeal(healerDruid, "Rejuvenation", EventType.hot_tick, 13000, "Rogue", 15000)
        );

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertEquals(1, result.size(), "hot_tick alone is passive; gap should be detected");
        assertEquals(GapSeverity.SUB_40, result.get(0).getSeverity());
    }

    /**
     * Intentional response: hot_application (new HoT cast) within 3 seconds -> not a gap
     */
    @Test
    void hotApplication_isIntentional_noGap() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Slam", 10000, "Rogue", new BigDecimal("38.00"))
        );

        // New HoT application = intentional response
        List<HealingEvent> healingEvents = List.of(
                makeHeal(healerDruid, "Rejuvenation", EventType.hot_application, 11500, "Rogue", 5000)
        );

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertTrue(result.isEmpty(), "hot_application is intentional; no gap");
    }

    /**
     * Absorb apply within window counts as intentional response -> no gap
     */
    @Test
    void absorbApply_isIntentional_noGap() {
        List<DamageEvent> damageEvents = List.of(
                makeDamage("Slam", 10000, "Rogue", new BigDecimal("35.00"))
        );

        List<HealingEvent> healingEvents = List.of(
                makeHeal(healerDruid, "Power Word: Shield", EventType.absorb_apply, 12000, "Rogue", 50000)
        );

        List<GapEvent> result = detector.detect(damageEvents, healingEvents, fight);

        assertTrue(result.isEmpty(), "absorb_apply is intentional; no gap");
    }

    @Test
    void emptyInputs_returnsEmpty() {
        assertTrue(detector.detect(Collections.emptyList(), Collections.emptyList(), fight).isEmpty());
        assertTrue(detector.detect(null, null, fight).isEmpty());
    }

    // --- Helper methods ---

    private DamageEvent makeDamage(String spellName, long timestampMs, String target, BigDecimal hpPct) {
        DamageEvent de = new DamageEvent();
        de.setSpellName(spellName);
        de.setSpellId(1);
        de.setTimestampMs(timestampMs);
        de.setTargetPlayer(target);
        de.setHpRemainingPct(hpPct);
        de.setAmount(100000);
        de.setOverkill(0);
        de.setSourceName("Boss");
        de.setSourceIsBoss(true);
        de.setFight(fight);
        return de;
    }

    private DamageEvent makeDamageWithOverkill(String spellName, long timestampMs, String target,
                                                BigDecimal hpPct, int overkill) {
        DamageEvent de = makeDamage(spellName, timestampMs, target, hpPct);
        de.setOverkill(overkill);
        return de;
    }

    private HealingEvent makeHeal(Healer healer, String spellName, EventType eventType,
                                   long timestampMs, String target, int amount) {
        HealingEvent he = new HealingEvent();
        he.setHealer(healer);
        he.setSpellName(spellName);
        he.setSpellId(1);
        he.setEventType(eventType);
        he.setTimestampMs(timestampMs);
        he.setTargetPlayer(target);
        he.setAmount(amount);
        he.setOverheal(0);
        he.setIsCooldown(false);
        he.setFight(fight);
        return he;
    }
}
