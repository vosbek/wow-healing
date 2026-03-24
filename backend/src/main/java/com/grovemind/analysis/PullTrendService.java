package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.FightRepository;
import com.grovemind.domain.repository.GapEventRepository;
import com.grovemind.domain.repository.OverlapEventRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Compares overlap/gap events across pulls of the same boss on the same raid night
 * to identify trends: improving, worsening, stable, or new patterns.
 */
@Service
public class PullTrendService {

    private static final long TIMESTAMP_TOLERANCE_MS = 5000;

    private final FightRepository fightRepository;
    private final OverlapEventRepository overlapEventRepository;
    private final GapEventRepository gapEventRepository;

    public PullTrendService(FightRepository fightRepository,
                            OverlapEventRepository overlapEventRepository,
                            GapEventRepository gapEventRepository) {
        this.fightRepository = fightRepository;
        this.overlapEventRepository = overlapEventRepository;
        this.gapEventRepository = gapEventRepository;
    }

    /**
     * Analyze trends for a specific fight compared to prior pulls of the same boss
     * on the same raid night.
     *
     * @param currentFight the fight to analyze
     * @return list of trend entries for each overlap/gap in the current fight
     */
    public List<TrendEntry> analyzeTrends(Fight currentFight) {
        // Find all pulls of the same boss on the same raid night
        List<Fight> allPulls = fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(
                currentFight.getTeam().getId(), currentFight.getRaidNightDate());

        // Filter to same boss
        List<Fight> sameBossPulls = allPulls.stream()
                .filter(f -> f.getBossName().equals(currentFight.getBossName()))
                .toList();

        // Find prior pulls (before current fight's start time)
        List<Fight> priorPulls = sameBossPulls.stream()
                .filter(f -> f.getStartTime().isBefore(currentFight.getStartTime()))
                .toList();

        // Load current fight events
        List<OverlapEvent> currentOverlaps = overlapEventRepository.findByFightIdOrderByTimestampMs(
                currentFight.getId());
        List<GapEvent> currentGaps = gapEventRepository.findByFightIdOrderByTimestampMs(
                currentFight.getId());

        // Load prior pull events
        List<List<OverlapEvent>> priorOverlapsByPull = new ArrayList<>();
        List<List<GapEvent>> priorGapsByPull = new ArrayList<>();
        for (Fight prior : priorPulls) {
            priorOverlapsByPull.add(overlapEventRepository.findByFightIdOrderByTimestampMs(prior.getId()));
            priorGapsByPull.add(gapEventRepository.findByFightIdOrderByTimestampMs(prior.getId()));
        }

        List<TrendEntry> trends = new ArrayList<>();

        // Analyze overlap trends
        for (OverlapEvent overlap : currentOverlaps) {
            Trend trend = determineOverlapTrend(overlap, priorOverlapsByPull);
            trends.add(new TrendEntry(
                    "overlap",
                    overlap.getTimestampMs(),
                    overlap.getDamageEventDescription(),
                    null,
                    overlap.getHealerIds(),
                    trend
            ));
        }

        // Analyze gap trends
        for (GapEvent gap : currentGaps) {
            Trend trend = determineGapTrend(gap, priorGapsByPull);
            trends.add(new TrendEntry(
                    "gap",
                    gap.getTimestampMs(),
                    null,
                    gap.getTargetPlayer(),
                    null,
                    trend
            ));
        }

        // Check for patterns that improved (present in prior pulls but absent in current)
        for (List<OverlapEvent> priorOverlaps : priorOverlapsByPull) {
            for (OverlapEvent priorOverlap : priorOverlaps) {
                boolean presentInCurrent = currentOverlaps.stream()
                        .anyMatch(co -> matchesOverlap(co, priorOverlap));
                if (!presentInCurrent) {
                    // Check if this was in the most recent prior pull
                    if (priorOverlapsByPull.indexOf(priorOverlaps) == priorOverlapsByPull.size() - 1) {
                        trends.add(new TrendEntry(
                                "overlap",
                                priorOverlap.getTimestampMs(),
                                priorOverlap.getDamageEventDescription(),
                                null,
                                priorOverlap.getHealerIds(),
                                Trend.IMPROVING
                        ));
                    }
                }
            }
        }

        for (List<GapEvent> priorGaps : priorGapsByPull) {
            for (GapEvent priorGap : priorGaps) {
                boolean presentInCurrent = currentGaps.stream()
                        .anyMatch(cg -> matchesGap(cg, priorGap));
                if (!presentInCurrent) {
                    if (priorGapsByPull.indexOf(priorGaps) == priorGapsByPull.size() - 1) {
                        trends.add(new TrendEntry(
                                "gap",
                                priorGap.getTimestampMs(),
                                null,
                                priorGap.getTargetPlayer(),
                                null,
                                Trend.IMPROVING
                        ));
                    }
                }
            }
        }

        return trends;
    }

    private Trend determineOverlapTrend(OverlapEvent current, List<List<OverlapEvent>> priorPullOverlaps) {
        if (priorPullOverlaps.isEmpty()) {
            return Trend.NEW;
        }

        boolean foundInAnyPrior = false;
        boolean foundInMostRecent = false;

        for (int i = 0; i < priorPullOverlaps.size(); i++) {
            boolean found = priorPullOverlaps.get(i).stream()
                    .anyMatch(prior -> matchesOverlap(current, prior));
            if (found) {
                foundInAnyPrior = true;
                if (i == priorPullOverlaps.size() - 1) {
                    foundInMostRecent = true;
                }
            }
        }

        if (!foundInAnyPrior) {
            return Trend.NEW;
        }

        if (foundInMostRecent) {
            return Trend.STABLE;
        }

        // Was present in older pulls but not in the most recent one — worsening (it came back)
        return Trend.WORSENING;
    }

    private Trend determineGapTrend(GapEvent current, List<List<GapEvent>> priorPullGaps) {
        if (priorPullGaps.isEmpty()) {
            return Trend.NEW;
        }

        boolean foundInAnyPrior = false;
        boolean foundInMostRecent = false;

        for (int i = 0; i < priorPullGaps.size(); i++) {
            boolean found = priorPullGaps.get(i).stream()
                    .anyMatch(prior -> matchesGap(current, prior));
            if (found) {
                foundInAnyPrior = true;
                if (i == priorPullGaps.size() - 1) {
                    foundInMostRecent = true;
                }
            }
        }

        if (!foundInAnyPrior) {
            return Trend.NEW;
        }

        if (foundInMostRecent) {
            return Trend.STABLE;
        }

        return Trend.WORSENING;
    }

    private boolean matchesOverlap(OverlapEvent a, OverlapEvent b) {
        return Math.abs(a.getTimestampMs() - b.getTimestampMs()) <= TIMESTAMP_TOLERANCE_MS
                && hasCommonHealers(a.getHealerIds(), b.getHealerIds());
    }

    private boolean matchesGap(GapEvent a, GapEvent b) {
        return Math.abs(a.getTimestampMs() - b.getTimestampMs()) <= TIMESTAMP_TOLERANCE_MS
                && a.getTargetPlayer().equals(b.getTargetPlayer());
    }

    private boolean hasCommonHealers(List<Long> a, List<Long> b) {
        if (a == null || b == null) return false;
        for (Long id : a) {
            if (b.contains(id)) return true;
        }
        return false;
    }

    public enum Trend {
        IMPROVING, WORSENING, STABLE, NEW
    }

    public record TrendEntry(
            String eventType,
            long timestampMs,
            String damageEventDescription,
            String targetPlayer,
            List<Long> healerIds,
            Trend trend
    ) {}
}
