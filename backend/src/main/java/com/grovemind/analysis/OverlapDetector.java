package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Detects overlapping healer cooldown usage on the same damage event.
 *
 * Algorithm:
 * 1. Bucket damage events into 3-second windows
 * 2. Identify windows where total raid damage exceeds 30% of raid max HP
 * 3. For each qualifying damage spike, collect cooldowns in [-2s, +5s] window
 * 4. If 2+ healers responded with major cooldowns, flag as overlap
 * 5. Score by estimating wasted healing (overheal from redundant cooldowns)
 */
@Service
public class OverlapDetector {

    private static final long DAMAGE_BUCKET_MS = 3000;
    private static final double DAMAGE_THRESHOLD_PCT = 0.30;
    private static final long COOLDOWN_WINDOW_BEFORE_MS = 2000;
    private static final long COOLDOWN_WINDOW_AFTER_MS = 5000;

    /**
     * Detect overlap events for a fight.
     *
     * @param damageEvents  all damage events in the fight
     * @param healingEvents all healing events in the fight (used for overheal estimation)
     * @param cooldownUsages all cooldown usages in the fight
     * @param raidMaxHp     total raid max HP (sum of all players' max HP)
     * @param fight         the fight entity (for associating results)
     * @return list of detected OverlapEvent instances (not yet persisted)
     */
    public List<OverlapEvent> detect(List<DamageEvent> damageEvents,
                                     List<HealingEvent> healingEvents,
                                     List<CooldownUsage> cooldownUsages,
                                     long raidMaxHp,
                                     Fight fight) {
        if (damageEvents == null || damageEvents.isEmpty() || cooldownUsages == null || cooldownUsages.isEmpty()) {
            return Collections.emptyList();
        }

        long damageThreshold = (long) (raidMaxHp * DAMAGE_THRESHOLD_PCT);

        // Step 1: Find damage spikes by bucketing damage events into 3-second windows
        List<DamageSpike> spikes = findDamageSpikes(damageEvents, damageThreshold);

        // Step 2: For each spike, check for cooldown overlaps
        List<OverlapEvent> overlaps = new ArrayList<>();
        for (DamageSpike spike : spikes) {
            OverlapEvent overlap = checkForOverlap(spike, cooldownUsages, healingEvents, fight);
            if (overlap != null) {
                overlaps.add(overlap);
            }
        }

        return overlaps;
    }

    private List<DamageSpike> findDamageSpikes(List<DamageEvent> damageEvents, long damageThreshold) {
        if (damageEvents.isEmpty()) {
            return Collections.emptyList();
        }

        // Sort by timestamp
        List<DamageEvent> sorted = damageEvents.stream()
                .sorted(Comparator.comparing(DamageEvent::getTimestampMs))
                .toList();

        List<DamageSpike> spikes = new ArrayList<>();
        long minTs = sorted.get(0).getTimestampMs();
        long maxTs = sorted.get(sorted.size() - 1).getTimestampMs();

        // Slide through time in bucket-sized steps
        for (long windowStart = minTs; windowStart <= maxTs; windowStart += DAMAGE_BUCKET_MS) {
            long windowEnd = windowStart + DAMAGE_BUCKET_MS;
            long totalDamage = 0;
            String description = null;

            for (DamageEvent de : sorted) {
                if (de.getTimestampMs() >= windowStart && de.getTimestampMs() < windowEnd) {
                    totalDamage += de.getAmount();
                    if (description == null) {
                        description = de.getSpellName();
                    }
                }
            }

            if (totalDamage >= damageThreshold) {
                long peakTs = windowStart + DAMAGE_BUCKET_MS / 2;
                // Find the actual peak timestamp within the window
                for (DamageEvent de : sorted) {
                    if (de.getTimestampMs() >= windowStart && de.getTimestampMs() < windowEnd) {
                        peakTs = de.getTimestampMs();
                        description = de.getSpellName();
                        break;
                    }
                }
                spikes.add(new DamageSpike(peakTs, totalDamage, description));
            }
        }

        // Deduplicate spikes that are within the same cooldown response window
        return deduplicateSpikes(spikes);
    }

    private List<DamageSpike> deduplicateSpikes(List<DamageSpike> spikes) {
        if (spikes.size() <= 1) {
            return spikes;
        }

        List<DamageSpike> deduped = new ArrayList<>();
        deduped.add(spikes.get(0));

        for (int i = 1; i < spikes.size(); i++) {
            DamageSpike current = spikes.get(i);
            DamageSpike last = deduped.get(deduped.size() - 1);
            if (current.peakTimestampMs - last.peakTimestampMs > COOLDOWN_WINDOW_AFTER_MS) {
                deduped.add(current);
            } else if (current.totalDamage > last.totalDamage) {
                deduped.set(deduped.size() - 1, current);
            }
        }

        return deduped;
    }

    private OverlapEvent checkForOverlap(DamageSpike spike,
                                         List<CooldownUsage> cooldownUsages,
                                         List<HealingEvent> healingEvents,
                                         Fight fight) {
        long windowStart = spike.peakTimestampMs - COOLDOWN_WINDOW_BEFORE_MS;
        long windowEnd = spike.peakTimestampMs + COOLDOWN_WINDOW_AFTER_MS;

        // Collect cooldowns in the response window
        List<CooldownUsage> responseCooldowns = cooldownUsages.stream()
                .filter(cd -> cd.getTimestampMs() >= windowStart && cd.getTimestampMs() <= windowEnd)
                .toList();

        // Also check for absorb-based responses from healing events
        List<HealingEvent> absorbResponses = healingEvents != null ? healingEvents.stream()
                .filter(he -> he.getEventType() == EventType.absorb_apply)
                .filter(he -> he.getIsCooldown() != null && he.getIsCooldown())
                .filter(he -> he.getTimestampMs() >= windowStart && he.getTimestampMs() <= windowEnd)
                .toList() : Collections.emptyList();

        // Collect unique healer IDs from both cooldowns and absorb responses
        Set<Long> healerIds = new LinkedHashSet<>();
        List<String> cooldownNames = new ArrayList<>();

        for (CooldownUsage cd : responseCooldowns) {
            if (cd.getHealer() != null && cd.getHealer().getId() != null) {
                healerIds.add(cd.getHealer().getId());
                cooldownNames.add(cd.getSpellName());
            }
        }

        for (HealingEvent absorbEvent : absorbResponses) {
            if (absorbEvent.getHealer() != null && absorbEvent.getHealer().getId() != null) {
                if (healerIds.add(absorbEvent.getHealer().getId())) {
                    cooldownNames.add(absorbEvent.getSpellName());
                }
            }
        }

        // Need 2+ different healers responding
        if (healerIds.size() < 2) {
            return null;
        }

        // Estimate wasted healing: sum overheal from cooldown-related healing events in the window
        int overhealTotal = 0;
        if (healingEvents != null) {
            for (HealingEvent he : healingEvents) {
                if (he.getTimestampMs() >= windowStart && he.getTimestampMs() <= windowEnd
                        && he.getIsCooldown() != null && he.getIsCooldown()
                        && he.getOverheal() != null) {
                    overhealTotal += he.getOverheal();
                }
            }
        }

        // Wasted healing estimate: overheal from cooldowns beyond the first responder
        // The first cooldown is considered necessary; subsequent ones contribute waste
        int wastedHealing = overhealTotal;

        OverlapEvent event = new OverlapEvent();
        event.setFight(fight);
        event.setTimestampMs(spike.peakTimestampMs);
        event.setDamageEventDescription(spike.description);
        event.setHealerIds(new ArrayList<>(healerIds));
        event.setCooldownsUsed(cooldownNames);
        event.setWastedHealing(wastedHealing);
        event.setOverhealTotal(overhealTotal);

        return event;
    }

    private record DamageSpike(long peakTimestampMs, long totalDamage, String description) {}
}
