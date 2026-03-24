package com.grovemind.integration.wcl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grovemind.domain.model.*;
import com.grovemind.integration.wcl.dto.WclDamageEventResponse;
import com.grovemind.integration.wcl.dto.WclHealingEventResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for WclFightParser. No Spring context or database needed.
 */
class WclFightParserTest {

    private WclFightParser parser;
    private ObjectMapper objectMapper;
    private Fight fight;
    private Map<Integer, Healer> healerLookup;
    private static final long FIGHT_START_TIME = 5000L;

    @BeforeEach
    void setUp() {
        parser = new WclFightParser();
        objectMapper = new ObjectMapper();

        // Create a test fight
        fight = new Fight();
        fight.setId(1L);

        Team team = new Team();
        team.setId(1L);
        team.setName("Test Team");
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());

        fight.setTeam(team);
        fight.setWclReportCode("abc123");
        fight.setWclFightId(1);
        fight.setBossName("Test Boss");
        fight.setDurationMs(60000L);
        fight.setIsKill(true);
        fight.setStartTime(LocalDateTime.now());
        fight.setRaidNightDate(LocalDate.now());
        fight.setImportStatus(ImportStatus.PENDING);
        fight.setCreatedAt(LocalDateTime.now());

        // Create healer lookup
        healerLookup = new HashMap<>();

        Healer druid = createHealer(1L, team, "Treebeard", "Druid", "Restoration");
        Healer priest = createHealer(2L, team, "Discmeister", "Priest", "Discipline");
        Healer shaman = createHealer(3L, team, "Shamanator", "Shaman", "Restoration");
        Healer holyPriest = createHealer(4L, team, "Holyroller", "Priest", "Holy");

        healerLookup.put(1, druid);
        healerLookup.put(2, priest);
        healerLookup.put(3, shaman);
        healerLookup.put(4, holyPriest);
    }

    @Test
    void directHeals_mappedCorrectly() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // First event: Regrowth direct heal
        HealingEvent regrowth = result.stream()
                .filter(e -> e.getSpellName().equals("Regrowth"))
                .findFirst()
                .orElseThrow();

        assertThat(regrowth.getEventType()).isEqualTo(EventType.direct_heal);
        assertThat(regrowth.getAmount()).isEqualTo(50000);
        assertThat(regrowth.getOverheal()).isEqualTo(0);
        assertThat(regrowth.getHealer().getCharacterName()).isEqualTo("Treebeard");
        assertThat(regrowth.getIsCooldown()).isFalse();
    }

    @Test
    void hotApplication_mappedCorrectly() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Rejuvenation applybuff -> hot_application
        HealingEvent rejuvApply = result.stream()
                .filter(e -> e.getSpellName().equals("Rejuvenation") && e.getEventType() == EventType.hot_application)
                .findFirst()
                .orElseThrow();

        assertThat(rejuvApply.getEventType()).isEqualTo(EventType.hot_application);
        assertThat(rejuvApply.getSpellId()).isEqualTo(774);
    }

    @Test
    void hotTick_mappedCorrectly() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Rejuvenation refreshbuff -> hot_tick
        HealingEvent rejuvTick = result.stream()
                .filter(e -> e.getSpellName().equals("Rejuvenation") && e.getEventType() == EventType.hot_tick)
                .findFirst()
                .orElseThrow();

        assertThat(rejuvTick.getEventType()).isEqualTo(EventType.hot_tick);
        assertThat(rejuvTick.getAmount()).isEqualTo(12000);
        assertThat(rejuvTick.getOverheal()).isEqualTo(3000);
    }

    @Test
    void discPriestAbsorbs_mappedToAbsorbApplyAndConsume() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // PW:Shield absorb -> absorb_apply
        HealingEvent absorbApply = result.stream()
                .filter(e -> e.getSpellName().equals("Power Word: Shield") && e.getEventType() == EventType.absorb_apply)
                .findFirst()
                .orElseThrow();

        assertThat(absorbApply.getHealer().getCharacterName()).isEqualTo("Discmeister");
        assertThat(absorbApply.getAmount()).isEqualTo(80000);

        // PW:Shield removebuff -> absorb_consume
        HealingEvent absorbConsume = result.stream()
                .filter(e -> e.getSpellName().equals("Power Word: Shield") && e.getEventType() == EventType.absorb_consume)
                .findFirst()
                .orElseThrow();

        assertThat(absorbConsume.getHealer().getCharacterName()).isEqualTo("Discmeister");
        assertThat(absorbConsume.getAmount()).isEqualTo(60000);
    }

    @Test
    void majorCooldownDetection_tranquility() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Tranquility (spell ID 740) should be marked as cooldown
        HealingEvent tranq = result.stream()
                .filter(e -> e.getSpellId() == 740)
                .findFirst()
                .orElseThrow();

        assertThat(tranq.getIsCooldown()).isTrue();
        assertThat(tranq.getSpellName()).isEqualTo("Tranquility");
    }

    @Test
    void majorCooldownDetection_spiritLinkTotem() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Spirit Link Totem (spell ID 98008) should be marked as cooldown
        HealingEvent slt = result.stream()
                .filter(e -> e.getSpellId() == 98008)
                .findFirst()
                .orElseThrow();

        assertThat(slt.getIsCooldown()).isTrue();
    }

    @Test
    void majorCooldownDetection_divineHymn() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Divine Hymn (spell ID 64843) should be marked as cooldown
        HealingEvent hymn = result.stream()
                .filter(e -> e.getSpellId() == 64843)
                .findFirst()
                .orElseThrow();

        assertThat(hymn.getIsCooldown()).isTrue();
    }

    @Test
    void nonCooldownSpells_notMarkedAsCooldown() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // Regrowth (8936) is not a raid cooldown
        HealingEvent regrowth = result.stream()
                .filter(e -> e.getSpellId() == 8936)
                .findFirst()
                .orElseThrow();

        assertThat(regrowth.getIsCooldown()).isFalse();
    }

    @Test
    void timestampNormalization_relativeToFightStart() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> result = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);

        // First event timestamp is 5000, fight starts at 5000 -> normalized to 0
        HealingEvent first = result.get(0);
        assertThat(first.getTimestampMs()).isEqualTo(0L);

        // Tranquility timestamp is 10000, fight starts at 5000 -> normalized to 5000
        HealingEvent tranq = result.stream()
                .filter(e -> e.getSpellId() == 740)
                .findFirst()
                .orElseThrow();
        assertThat(tranq.getTimestampMs()).isEqualTo(5000L);
    }

    @Test
    void damageEvents_parsedCorrectly() throws Exception {
        List<WclDamageEventResponse> events = loadDamageEvents();

        List<DamageEvent> result = parser.parseDamageEvents(events, fight, FIGHT_START_TIME);

        assertThat(result).hasSize(4);

        // Boss damage event
        DamageEvent bossHit = result.get(0);
        assertThat(bossHit.getSourceName()).isEqualTo("Lich King");
        assertThat(bossHit.getSourceIsBoss()).isTrue();
        assertThat(bossHit.getAmount()).isEqualTo(45000);
        assertThat(bossHit.getTargetPlayer()).isEqualTo("Tankington");
    }

    @Test
    void damageEvents_hpRemainingPctComputed() throws Exception {
        List<WclDamageEventResponse> events = loadDamageEvents();

        List<DamageEvent> result = parser.parseDamageEvents(events, fight, FIGHT_START_TIME);

        // First event: 550000/600000 = 91.67%
        DamageEvent first = result.get(0);
        assertThat(first.getHpRemainingPct()).isEqualByComparingTo(new BigDecimal("91.67"));

        // Second event: 280000/400000 = 70.00%
        DamageEvent second = result.get(1);
        assertThat(second.getHpRemainingPct()).isEqualByComparingTo(new BigDecimal("70.00"));

        // Third event: 0/400000 = 0.00% (dead)
        DamageEvent third = result.get(2);
        assertThat(third.getHpRemainingPct()).isEqualByComparingTo(new BigDecimal("0.00"));
    }

    @Test
    void damageEvents_sourceIsBossFlagSet() throws Exception {
        List<WclDamageEventResponse> events = loadDamageEvents();

        List<DamageEvent> result = parser.parseDamageEvents(events, fight, FIGHT_START_TIME);

        // Boss NPC (not friendly) -> sourceIsBoss = true
        assertThat(result.get(0).getSourceIsBoss()).isTrue();
        assertThat(result.get(1).getSourceIsBoss()).isTrue();
        assertThat(result.get(2).getSourceIsBoss()).isTrue();

        // Friendly source (self-damage) -> sourceIsBoss = false
        assertThat(result.get(3).getSourceIsBoss()).isFalse();
    }

    @Test
    void damageEvents_timestampNormalized() throws Exception {
        List<WclDamageEventResponse> events = loadDamageEvents();

        List<DamageEvent> result = parser.parseDamageEvents(events, fight, FIGHT_START_TIME);

        // First event: 5200 - 5000 = 200
        assertThat(result.get(0).getTimestampMs()).isEqualTo(200L);
        // Second event: 6500 - 5000 = 1500
        assertThat(result.get(1).getTimestampMs()).isEqualTo(1500L);
    }

    @Test
    void damageEvents_overkillTracked() throws Exception {
        List<WclDamageEventResponse> events = loadDamageEvents();

        List<DamageEvent> result = parser.parseDamageEvents(events, fight, FIGHT_START_TIME);

        // Third event has overkill
        assertThat(result.get(2).getOverkill()).isEqualTo(50000);
        // Others have zero overkill
        assertThat(result.get(0).getOverkill()).isEqualTo(0);
    }

    @Test
    void extractCooldownUsages_deduplicatesWithinWindow() throws Exception {
        List<WclHealingEventResponse> events = loadHealingEvents();

        List<HealingEvent> parsed = parser.parseHealingEvents(events, fight, FIGHT_START_TIME, healerLookup);
        List<CooldownUsage> cooldowns = parser.extractCooldownUsages(parsed);

        // Should have 3 unique cooldown usages: Tranquility, Spirit Link Totem, Divine Hymn
        assertThat(cooldowns).hasSize(3);

        assertThat(cooldowns.stream().map(CooldownUsage::getSpellId))
                .containsExactlyInAnyOrder(740, 98008, 64843);
    }

    @Test
    void unknownSourceId_skipsEvent() throws Exception {
        WclHealingEventResponse unknownSource = new WclHealingEventResponse(
                6000, 999, "UnknownHealer", 10, "Tankington",
                8936, "Regrowth", 30000, 0, "heal"
        );

        List<HealingEvent> result = parser.parseHealingEvents(
                List.of(unknownSource), fight, FIGHT_START_TIME, healerLookup);

        assertThat(result).isEmpty();
    }

    @Test
    void eventTypeMapping_coversAllTypes() {
        assertThat(WclFightParser.mapEventType("heal")).isEqualTo(EventType.direct_heal);
        assertThat(WclFightParser.mapEventType("applybuff")).isEqualTo(EventType.hot_application);
        assertThat(WclFightParser.mapEventType("refreshbuff")).isEqualTo(EventType.hot_tick);
        assertThat(WclFightParser.mapEventType("absorb")).isEqualTo(EventType.absorb_apply);
        assertThat(WclFightParser.mapEventType("removebuff")).isEqualTo(EventType.absorb_consume);
        assertThat(WclFightParser.mapEventType(null)).isEqualTo(EventType.direct_heal);
        assertThat(WclFightParser.mapEventType("unknown_type")).isEqualTo(EventType.direct_heal);
    }

    @Test
    void isCooldownSpell_recognizesKnownCooldowns() {
        assertThat(WclFightParser.isCooldownSpell(740)).isTrue();     // Tranquility
        assertThat(WclFightParser.isCooldownSpell(98008)).isTrue();   // Spirit Link Totem
        assertThat(WclFightParser.isCooldownSpell(108280)).isTrue();  // Healing Tide Totem
        assertThat(WclFightParser.isCooldownSpell(64843)).isTrue();   // Divine Hymn
        assertThat(WclFightParser.isCooldownSpell(62618)).isTrue();   // Power Word: Barrier
        assertThat(WclFightParser.isCooldownSpell(31821)).isTrue();   // Aura Mastery
        assertThat(WclFightParser.isCooldownSpell(363534)).isTrue();  // Rewind
        assertThat(WclFightParser.isCooldownSpell(8936)).isFalse();   // Regrowth - not a CD
        assertThat(WclFightParser.isCooldownSpell(774)).isFalse();    // Rejuvenation - not a CD
    }

    // -- Helper methods --

    private Healer createHealer(Long id, Team team, String name, String className, String specName) {
        Healer healer = new Healer();
        healer.setId(id);
        healer.setTeam(team);
        healer.setCharacterName(name);
        healer.setClassName(className);
        healer.setSpecName(specName);
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());
        return healer;
    }

    private List<WclHealingEventResponse> loadHealingEvents() throws Exception {
        InputStream is = getClass().getResourceAsStream("/wcl/healing-events-sample.json");
        return objectMapper.readValue(is, new TypeReference<>() {});
    }

    private List<WclDamageEventResponse> loadDamageEvents() throws Exception {
        InputStream is = getClass().getResourceAsStream("/wcl/damage-events-sample.json");
        return objectMapper.readValue(is, new TypeReference<>() {});
    }
}
