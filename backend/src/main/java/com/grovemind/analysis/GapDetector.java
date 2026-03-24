package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Detects healing gaps: moments where a player takes significant damage
 * and receives no meaningful intentional healing response.
 *
 * Algorithm:
 * 1. Track player HP over time from damage events
 * 2. When any player drops below 40% HP, start a 3-second response window
 * 3. Check for direct heals or new HoT applications (not existing HoT ticks)
 * 4. If no intentional response, create GapEvent with severity scoring
 */
@Service
public class GapDetector {

    private static final BigDecimal HP_THRESHOLD = new BigDecimal("40.00");
    private static final BigDecimal DEATH_THRESHOLD = new BigDecimal("20.00");
    private static final long RESPONSE_WINDOW_MS = 3000;

    /**
     * Detect healing gaps for a fight.
     *
     * @param damageEvents  all damage events in the fight
     * @param healingEvents all healing events in the fight
     * @param fight         the fight entity
     * @return list of detected GapEvent instances (not yet persisted)
     */
    public List<GapEvent> detect(List<DamageEvent> damageEvents,
                                 List<HealingEvent> healingEvents,
                                 Fight fight) {
        if (damageEvents == null || damageEvents.isEmpty()) {
            return Collections.emptyList();
        }

        List<HealingEvent> heals = healingEvents != null ? healingEvents : Collections.emptyList();

        // Sort damage events by timestamp
        List<DamageEvent> sorted = damageEvents.stream()
                .sorted(Comparator.comparing(DamageEvent::getTimestampMs))
                .toList();

        List<GapEvent> gaps = new ArrayList<>();
        // Track which player+timestamp combos we've already evaluated to avoid duplicates
        Set<String> evaluated = new HashSet<>();

        for (DamageEvent de : sorted) {
            if (de.getHpRemainingPct() == null) {
                continue;
            }

            if (de.getHpRemainingPct().compareTo(HP_THRESHOLD) < 0) {
                String key = de.getTargetPlayer() + "@" + de.getTimestampMs();
                if (evaluated.contains(key)) {
                    continue;
                }
                evaluated.add(key);

                // Check if the player died (hp = 0 or overkill > 0)
                boolean died = isPlayerDead(de, sorted);

                // Check for intentional healing response within the response window
                boolean hasIntentionalResponse = hasIntentionalHealingResponse(
                        de.getTargetPlayer(), de.getTimestampMs(), heals);

                if (!hasIntentionalResponse) {
                    GapEvent gap = new GapEvent();
                    gap.setFight(fight);
                    gap.setTimestampMs(de.getTimestampMs());
                    gap.setTargetPlayer(de.getTargetPlayer());
                    gap.setHpPercentageLow(de.getHpRemainingPct());
                    gap.setResultedInDeath(died);

                    if (died) {
                        gap.setSeverity(GapSeverity.DEATH);
                    } else if (de.getHpRemainingPct().compareTo(DEATH_THRESHOLD) < 0) {
                        gap.setSeverity(GapSeverity.SUB_20);
                    } else {
                        gap.setSeverity(GapSeverity.SUB_40);
                    }

                    // Calculate response delay: find earliest intentional heal after the damage
                    // (even if outside the 3s window, for reporting)
                    Integer responseDelayMs = findResponseDelay(de.getTargetPlayer(), de.getTimestampMs(), heals);
                    gap.setResponseDelayMs(responseDelayMs);

                    gaps.add(gap);
                }
            }
        }

        return gaps;
    }

    /**
     * Check for intentional healing response.
     * Intentional = direct_heal, hot_application, absorb_apply (new casts, not ticks)
     * hot_tick is NOT intentional (it's passive from an existing HoT)
     */
    private boolean hasIntentionalHealingResponse(String targetPlayer, long damageTimestampMs,
                                                   List<HealingEvent> healingEvents) {
        long windowEnd = damageTimestampMs + RESPONSE_WINDOW_MS;

        for (HealingEvent he : healingEvents) {
            if (he.getTimestampMs() > damageTimestampMs && he.getTimestampMs() <= windowEnd
                    && he.getTargetPlayer().equals(targetPlayer)
                    && isIntentionalHeal(he.getEventType())) {
                return true;
            }
        }
        return false;
    }

    private boolean isIntentionalHeal(EventType eventType) {
        return eventType == EventType.direct_heal
                || eventType == EventType.hot_application
                || eventType == EventType.absorb_apply;
    }

    private boolean isPlayerDead(DamageEvent triggerEvent, List<DamageEvent> allDamageEvents) {
        // Check if overkill > 0 on the trigger event
        if (triggerEvent.getOverkill() != null && triggerEvent.getOverkill() > 0) {
            return true;
        }
        // Check if HP remaining is 0
        if (triggerEvent.getHpRemainingPct() != null
                && triggerEvent.getHpRemainingPct().compareTo(BigDecimal.ZERO) == 0) {
            return true;
        }
        // Check for a subsequent damage event on the same player with overkill or 0 HP
        // within a very short window (500ms) indicating death
        for (DamageEvent de : allDamageEvents) {
            if (de.getTargetPlayer().equals(triggerEvent.getTargetPlayer())
                    && de.getTimestampMs() > triggerEvent.getTimestampMs()
                    && de.getTimestampMs() <= triggerEvent.getTimestampMs() + 500) {
                if ((de.getOverkill() != null && de.getOverkill() > 0)
                        || (de.getHpRemainingPct() != null
                            && de.getHpRemainingPct().compareTo(BigDecimal.ZERO) == 0)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Integer findResponseDelay(String targetPlayer, long damageTimestampMs,
                                       List<HealingEvent> healingEvents) {
        long earliest = Long.MAX_VALUE;
        for (HealingEvent he : healingEvents) {
            if (he.getTimestampMs() > damageTimestampMs
                    && he.getTargetPlayer().equals(targetPlayer)
                    && isIntentionalHeal(he.getEventType())
                    && he.getTimestampMs() < earliest) {
                earliest = he.getTimestampMs();
            }
        }
        return earliest == Long.MAX_VALUE ? null : (int) (earliest - damageTimestampMs);
    }
}
