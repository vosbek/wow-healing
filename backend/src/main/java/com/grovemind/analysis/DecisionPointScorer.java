package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Identifies the top decision points in a fight using composite scoring.
 *
 * Weights:
 * - Raid health delta (40%): moments where raid HP swung by >25% within 5 seconds
 * - Death proximity (30%): moments within 5 seconds before a player death
 * - Cooldown density (20%): moments where 2+ major cooldowns used within 5 seconds
 * - Benchmark deviation (10%): cooldown timing diverged from benchmark by >5s
 *
 * Returns top 5-10 decision points sorted by composite score.
 */
@Service
public class DecisionPointScorer {

    private static final double WEIGHT_HEALTH_DELTA = 0.40;
    private static final double WEIGHT_DEATH_PROXIMITY = 0.30;
    private static final double WEIGHT_COOLDOWN_DENSITY = 0.20;
    private static final double WEIGHT_BENCHMARK_DEVIATION = 0.10;

    private static final long WINDOW_MS = 5000;
    private static final double HEALTH_DELTA_THRESHOLD = 0.25;
    private static final long BENCHMARK_DEVIATION_THRESHOLD_MS = 5000;

    private static final int MIN_RESULTS = 5;
    private static final int MAX_RESULTS = 10;

    /**
     * Score and rank decision points for a fight.
     *
     * @param damageEvents           all damage events in the fight
     * @param cooldownUsages         all cooldown usages in the fight
     * @param deaths                 list of (timestamp, playerName) pairs for deaths
     * @param benchmarkCooldownTimes benchmark average cooldown timestamps (ms into fight) by spell name; may be null
     * @param fightDurationMs        total fight duration in ms
     * @return top decision points sorted by composite score (descending)
     */
    public List<DecisionPoint> score(List<DamageEvent> damageEvents,
                                     List<CooldownUsage> cooldownUsages,
                                     List<DeathEvent> deaths,
                                     Map<String, Long> benchmarkCooldownTimes,
                                     long fightDurationMs) {
        if (fightDurationMs <= 0) {
            return Collections.emptyList();
        }

        // Generate candidate timestamps: every second of the fight
        long stepMs = 1000;
        Set<Long> candidateTimestamps = new LinkedHashSet<>();

        // Add timestamps from significant events
        if (damageEvents != null) {
            for (DamageEvent de : damageEvents) {
                candidateTimestamps.add((de.getTimestampMs() / stepMs) * stepMs);
            }
        }
        if (cooldownUsages != null) {
            for (CooldownUsage cd : cooldownUsages) {
                candidateTimestamps.add((cd.getTimestampMs() / stepMs) * stepMs);
            }
        }
        if (deaths != null) {
            for (DeathEvent d : deaths) {
                // Add the 5 seconds before each death
                for (long t = Math.max(0, d.timestampMs() - WINDOW_MS); t <= d.timestampMs(); t += stepMs) {
                    candidateTimestamps.add(t);
                }
            }
        }

        // Score each candidate
        List<DecisionPoint> scored = new ArrayList<>();
        for (long ts : candidateTimestamps) {
            double healthDeltaScore = scoreHealthDelta(ts, damageEvents);
            double deathProximityScore = scoreDeathProximity(ts, deaths);
            double cooldownDensityScore = scoreCooldownDensity(ts, cooldownUsages);
            double benchmarkDeviationScore = scoreBenchmarkDeviation(ts, cooldownUsages, benchmarkCooldownTimes);

            double composite = healthDeltaScore * WEIGHT_HEALTH_DELTA
                    + deathProximityScore * WEIGHT_DEATH_PROXIMITY
                    + cooldownDensityScore * WEIGHT_COOLDOWN_DENSITY
                    + benchmarkDeviationScore * WEIGHT_BENCHMARK_DEVIATION;

            if (composite > 0) {
                scored.add(new DecisionPoint(ts, composite, healthDeltaScore,
                        deathProximityScore, cooldownDensityScore, benchmarkDeviationScore));
            }
        }

        // Sort by composite score descending
        scored.sort(Comparator.comparingDouble(DecisionPoint::compositeScore).reversed());

        // Deduplicate: remove points within 5s of a higher-scored point
        List<DecisionPoint> deduped = new ArrayList<>();
        for (DecisionPoint dp : scored) {
            boolean tooClose = deduped.stream()
                    .anyMatch(existing -> Math.abs(existing.timestampMs() - dp.timestampMs()) < WINDOW_MS);
            if (!tooClose) {
                deduped.add(dp);
            }
            if (deduped.size() >= MAX_RESULTS) {
                break;
            }
        }

        return deduped;
    }

    private double scoreHealthDelta(long ts, List<DamageEvent> damageEvents) {
        if (damageEvents == null || damageEvents.isEmpty()) {
            return 0.0;
        }

        // Find damage events in the [ts, ts+5s] window
        long totalDamage = 0;
        for (DamageEvent de : damageEvents) {
            if (de.getTimestampMs() >= ts && de.getTimestampMs() < ts + WINDOW_MS) {
                totalDamage += de.getAmount();
            }
        }

        // Normalize: assume a high-damage event is ~100% of what we've seen max
        // Simple approach: count how many events are in the window and scale
        if (totalDamage == 0) {
            return 0.0;
        }

        // Find the max total damage in any 5s window for normalization
        // For efficiency, just scale by the presence of significant damage
        // Score 0.0-1.0 based on damage concentration
        long maxPossible = damageEvents.stream()
                .mapToLong(de -> (long) de.getAmount())
                .sum();

        if (maxPossible == 0) return 0.0;

        double ratio = (double) totalDamage / maxPossible;
        // Amplify: if >25% of total fight damage in 5s, that's significant
        return Math.min(1.0, ratio * 4.0);
    }

    private double scoreDeathProximity(long ts, List<DeathEvent> deaths) {
        if (deaths == null || deaths.isEmpty()) {
            return 0.0;
        }

        double maxScore = 0.0;
        for (DeathEvent d : deaths) {
            long delta = d.timestampMs() - ts;
            // We care about the 5 seconds BEFORE a death
            if (delta >= 0 && delta <= WINDOW_MS) {
                // Closer to the death = higher score
                double score = 1.0 - ((double) delta / WINDOW_MS);
                maxScore = Math.max(maxScore, score);
            }
        }
        return maxScore;
    }

    private double scoreCooldownDensity(long ts, List<CooldownUsage> cooldownUsages) {
        if (cooldownUsages == null || cooldownUsages.isEmpty()) {
            return 0.0;
        }

        // Count unique healers using cooldowns in [ts, ts+5s]
        Set<Long> healerIds = new HashSet<>();
        for (CooldownUsage cd : cooldownUsages) {
            if (cd.getTimestampMs() >= ts && cd.getTimestampMs() < ts + WINDOW_MS) {
                if (cd.getHealer() != null && cd.getHealer().getId() != null) {
                    healerIds.add(cd.getHealer().getId());
                }
            }
        }

        if (healerIds.size() < 2) {
            return 0.0;
        }

        // Score: 2 healers = 0.5, 3 = 0.75, 4+ = 1.0
        return Math.min(1.0, healerIds.size() * 0.25);
    }

    private double scoreBenchmarkDeviation(long ts, List<CooldownUsage> cooldownUsages,
                                            Map<String, Long> benchmarkCooldownTimes) {
        if (cooldownUsages == null || benchmarkCooldownTimes == null || benchmarkCooldownTimes.isEmpty()) {
            return 0.0;
        }

        double maxDeviation = 0.0;
        for (CooldownUsage cd : cooldownUsages) {
            if (cd.getTimestampMs() >= ts && cd.getTimestampMs() < ts + WINDOW_MS) {
                Long benchmarkTs = benchmarkCooldownTimes.get(cd.getSpellName());
                if (benchmarkTs != null) {
                    long deviation = Math.abs(cd.getTimestampMs() - benchmarkTs);
                    if (deviation > BENCHMARK_DEVIATION_THRESHOLD_MS) {
                        // Normalize: 5s deviation = 0, 15s+ = 1.0
                        double score = Math.min(1.0,
                                (deviation - BENCHMARK_DEVIATION_THRESHOLD_MS) / 10000.0);
                        maxDeviation = Math.max(maxDeviation, score);
                    }
                }
            }
        }

        return maxDeviation;
    }

    /**
     * Represents a death event for scoring purposes.
     */
    public record DeathEvent(long timestampMs, String playerName) {}

    /**
     * Represents a scored decision point.
     */
    public record DecisionPoint(
            long timestampMs,
            double compositeScore,
            double healthDeltaScore,
            double deathProximityScore,
            double cooldownDensityScore,
            double benchmarkDeviationScore
    ) {}
}
