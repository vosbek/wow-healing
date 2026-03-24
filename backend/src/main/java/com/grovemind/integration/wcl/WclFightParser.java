package com.grovemind.integration.wcl;

import com.grovemind.domain.model.*;
import com.grovemind.integration.wcl.dto.WclDamageEventResponse;
import com.grovemind.integration.wcl.dto.WclHealingEventResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Parses WCL GraphQL healing and damage event responses into domain entities.
 * Handles event type mapping, cooldown detection, and timestamp normalization.
 */
@Component
public class WclFightParser {

    private static final Logger log = LoggerFactory.getLogger(WclFightParser.class);

    /**
     * Major raid cooldown spell IDs mapped to their class for detection.
     */
    private static final Set<Integer> RAID_COOLDOWN_SPELL_IDS = Set.of(
            // Druid
            740,        // Tranquility
            // Shaman
            98008,      // Spirit Link Totem
            108280,     // Healing Tide Totem
            // Priest (Holy)
            64843,      // Divine Hymn
            // Priest (Disc)
            62618,      // Power Word: Barrier
            // Paladin
            31821,      // Aura Mastery
            // Evoker (Preservation)
            363534,     // Rewind
            // Monk (Mistweaver)
            115310,     // Revival
            325197,     // Invoke Chi-Ji, the Red Crane
            // Additional common raid CDs
            197721,     // Flourish (Druid)
            15286,      // Vampiric Embrace (Shadow Priest)
            206150,     // Guardian of Ancient Kings (Protection Paladin raid CD variant)
            265202      // Holy Word: Salvation (Holy Priest)
    );

    /**
     * Parse WCL healing events into HealingEvent domain entities.
     *
     * @param wclEvents     the raw WCL healing event DTOs
     * @param fight         the Fight entity these events belong to
     * @param fightStartTime the absolute start time of the fight in WCL timestamps
     * @param healerLookup  map from WCL sourceID to Healer entity
     * @return list of parsed HealingEvent entities
     */
    public List<HealingEvent> parseHealingEvents(
            List<WclHealingEventResponse> wclEvents,
            Fight fight,
            long fightStartTime,
            Map<Integer, Healer> healerLookup) {

        List<HealingEvent> result = new ArrayList<>();

        for (WclHealingEventResponse wclEvent : wclEvents) {
            Healer healer = healerLookup.get(wclEvent.sourceID());
            if (healer == null) {
                log.debug("Skipping healing event from unknown source ID {}", wclEvent.sourceID());
                continue;
            }

            HealingEvent event = new HealingEvent();
            event.setFight(fight);
            event.setHealer(healer);
            event.setTargetPlayer(wclEvent.targetName() != null ? wclEvent.targetName() : "Unknown");
            event.setSpellId(wclEvent.abilityGameID());
            event.setSpellName(wclEvent.abilityName() != null ? wclEvent.abilityName() : "Unknown");
            event.setEventType(mapEventType(wclEvent.type()));
            event.setTimestampMs(wclEvent.timestamp() - fightStartTime);
            event.setAmount(wclEvent.amount());
            event.setOverheal(wclEvent.overheal());
            event.setIsCooldown(RAID_COOLDOWN_SPELL_IDS.contains(wclEvent.abilityGameID()));

            result.add(event);
        }

        return result;
    }

    /**
     * Extract CooldownUsage entities from healing events that are marked as cooldowns.
     * Only creates one CooldownUsage per unique (healer, spellId, ~timestamp window).
     *
     * @param healingEvents the parsed healing events
     * @return list of CooldownUsage entities
     */
    public List<CooldownUsage> extractCooldownUsages(List<HealingEvent> healingEvents) {
        Map<String, CooldownUsage> seen = new LinkedHashMap<>();

        for (HealingEvent event : healingEvents) {
            if (!Boolean.TRUE.equals(event.getIsCooldown())) {
                continue;
            }

            // Deduplicate by healer + spell within a 5-second window
            long windowKey = event.getTimestampMs() / 5000;
            String key = event.getHealer().getId() + ":" + event.getSpellId() + ":" + windowKey;

            if (!seen.containsKey(key)) {
                CooldownUsage usage = new CooldownUsage();
                usage.setFight(event.getFight());
                usage.setHealer(event.getHealer());
                usage.setSpellId(event.getSpellId());
                usage.setSpellName(event.getSpellName());
                usage.setTimestampMs(event.getTimestampMs());
                usage.setTargetPlayer(event.getTargetPlayer());
                seen.put(key, usage);
            }
        }

        return new ArrayList<>(seen.values());
    }

    /**
     * Parse WCL damage events into DamageEvent domain entities.
     *
     * @param wclEvents      the raw WCL damage event DTOs
     * @param fight          the Fight entity these events belong to
     * @param fightStartTime the absolute start time of the fight in WCL timestamps
     * @return list of parsed DamageEvent entities
     */
    public List<DamageEvent> parseDamageEvents(
            List<WclDamageEventResponse> wclEvents,
            Fight fight,
            long fightStartTime) {

        List<DamageEvent> result = new ArrayList<>();

        for (WclDamageEventResponse wclEvent : wclEvents) {
            DamageEvent event = new DamageEvent();
            event.setFight(fight);
            event.setTargetPlayer(wclEvent.targetName() != null ? wclEvent.targetName() : "Unknown");
            event.setSourceName(wclEvent.sourceName() != null ? wclEvent.sourceName() : "Unknown");
            event.setSourceIsBoss(!wclEvent.sourceIsFriendly());
            event.setSpellId(wclEvent.abilityGameID());
            event.setSpellName(wclEvent.abilityName() != null ? wclEvent.abilityName() : "Unknown");
            event.setTimestampMs(wclEvent.timestamp() - fightStartTime);
            event.setAmount(wclEvent.amount());
            event.setOverkill(wclEvent.overkill());

            // Compute HP remaining percentage
            if (wclEvent.maxHitPoints() > 0) {
                BigDecimal hpPct = BigDecimal.valueOf(wclEvent.hitPoints())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(wclEvent.maxHitPoints()), 2, RoundingMode.HALF_UP);
                event.setHpRemainingPct(hpPct);
            }

            result.add(event);
        }

        return result;
    }

    /**
     * Map WCL event type strings to our EventType enum.
     */
    static EventType mapEventType(String wclType) {
        if (wclType == null) {
            return EventType.direct_heal;
        }
        return switch (wclType.toLowerCase()) {
            case "heal" -> EventType.direct_heal;
            case "applybuff", "hot_application" -> EventType.hot_application;
            case "refreshbuff", "hot_tick" -> EventType.hot_tick;
            case "applybuffstack" -> EventType.hot_tick;
            case "absorb", "absorbed", "absorb_apply" -> EventType.absorb_apply;
            case "removebuff", "absorb_consume" -> EventType.absorb_consume;
            default -> EventType.direct_heal;
        };
    }

    /**
     * Check if a given spell ID is a known major raid cooldown.
     */
    public static boolean isCooldownSpell(int spellId) {
        return RAID_COOLDOWN_SPELL_IDS.contains(spellId);
    }
}
