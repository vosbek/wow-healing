package com.grovemind.analysis;

import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.FightRepository;
import com.grovemind.domain.repository.GapEventRepository;
import com.grovemind.domain.repository.OverlapEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for PullTrendService.
 * Compares overlap/gap events across 3 pulls of same boss on same raid night.
 */
@ExtendWith(MockitoExtension.class)
class PullTrendServiceTest {

    @Mock
    private FightRepository fightRepository;
    @Mock
    private OverlapEventRepository overlapEventRepository;
    @Mock
    private GapEventRepository gapEventRepository;

    private PullTrendService service;
    private Team team;
    private Fight pull1, pull2, pull3;

    @BeforeEach
    void setUp() {
        service = new PullTrendService(fightRepository, overlapEventRepository, gapEventRepository);

        team = new Team();
        team.setId(1L);

        LocalDate raidNight = LocalDate.of(2026, 3, 23);

        pull1 = makeFight(10L, "Fyrakk", raidNight,
                LocalDateTime.of(2026, 3, 23, 20, 0));
        pull2 = makeFight(20L, "Fyrakk", raidNight,
                LocalDateTime.of(2026, 3, 23, 20, 10));
        pull3 = makeFight(30L, "Fyrakk", raidNight,
                LocalDateTime.of(2026, 3, 23, 20, 20));
    }

    @Test
    void stablePattern_overlapInAllPulls_isStable() {
        // Overlap at ~15s in all 3 pulls (same healers, within +-5s)
        OverlapEvent overlap1 = makeOverlap(pull1, 15000, List.of(100L, 200L));
        OverlapEvent overlap2 = makeOverlap(pull2, 14500, List.of(100L, 200L));
        OverlapEvent overlap3 = makeOverlap(pull3, 15200, List.of(100L, 200L));

        setupMocks(pull3, List.of(overlap3), List.of(), List.of(overlap1), List.of(overlap2),
                List.of(), List.of());

        List<PullTrendService.TrendEntry> trends = service.analyzeTrends(pull3);

        // The overlap at ~15s is present in all pulls -> STABLE
        assertTrue(trends.stream()
                .anyMatch(t -> t.eventType().equals("overlap") && t.trend() == PullTrendService.Trend.STABLE),
                "Overlap present in all pulls should be STABLE");
    }

    @Test
    void newPattern_overlapOnlyInCurrentPull_isNew() {
        // Overlap only in pull3, not in pull1 or pull2
        OverlapEvent overlap3 = makeOverlap(pull3, 30000, List.of(100L, 300L));

        setupMocks(pull3, List.of(overlap3), List.of(), List.of(), List.of(),
                List.of(), List.of());

        List<PullTrendService.TrendEntry> trends = service.analyzeTrends(pull3);

        assertTrue(trends.stream()
                .anyMatch(t -> t.eventType().equals("overlap") && t.trend() == PullTrendService.Trend.NEW),
                "Overlap only in current pull should be NEW");
    }

    @Test
    void improvingPattern_gapInPriorPulls_absentInCurrent_isImproving() {
        // Gap at ~20s in pull1 and pull2, absent in pull3
        GapEvent gap1 = makeGap(pull1, 20000, "Warrior");
        GapEvent gap2 = makeGap(pull2, 20500, "Warrior");

        setupMocks(pull3, List.of(), List.of(), List.of(), List.of(),
                List.of(gap1), List.of(gap2));

        List<PullTrendService.TrendEntry> trends = service.analyzeTrends(pull3);

        assertTrue(trends.stream()
                .anyMatch(t -> t.eventType().equals("gap") && t.trend() == PullTrendService.Trend.IMPROVING),
                "Gap present in prior pulls but absent in current should be IMPROVING");
    }

    @Test
    void worseningPattern_overlapInOlderPullOnly_returnsInCurrent_isWorsening() {
        // Overlap existed in pull1 but NOT in pull2, then reappears in pull3
        OverlapEvent overlap1 = makeOverlap(pull1, 15000, List.of(100L, 200L));
        OverlapEvent overlap3 = makeOverlap(pull3, 15200, List.of(100L, 200L));

        setupMocks(pull3, List.of(overlap3), List.of(), List.of(overlap1), List.of(),
                List.of(), List.of());

        List<PullTrendService.TrendEntry> trends = service.analyzeTrends(pull3);

        assertTrue(trends.stream()
                .anyMatch(t -> t.eventType().equals("overlap") && t.trend() == PullTrendService.Trend.WORSENING),
                "Overlap absent in most recent prior but present in older + current should be WORSENING");
    }

    @Test
    void firstPull_allPatternsAreNew() {
        // No prior pulls
        Fight firstPull = makeFight(10L, "Fyrakk",
                LocalDate.of(2026, 3, 23),
                LocalDateTime.of(2026, 3, 23, 20, 0));

        when(fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(1L, firstPull.getRaidNightDate()))
                .thenReturn(List.of(firstPull));
        when(overlapEventRepository.findByFightIdOrderByTimestampMs(10L))
                .thenReturn(List.of(makeOverlap(firstPull, 15000, List.of(100L, 200L))));
        when(gapEventRepository.findByFightIdOrderByTimestampMs(10L))
                .thenReturn(List.of());

        List<PullTrendService.TrendEntry> trends = service.analyzeTrends(firstPull);

        assertTrue(trends.stream().allMatch(t -> t.trend() == PullTrendService.Trend.NEW),
                "All patterns in first pull should be NEW");
    }

    // --- Helpers ---

    private void setupMocks(Fight currentFight,
                            List<OverlapEvent> currentOverlaps,
                            List<GapEvent> currentGaps,
                            List<OverlapEvent> pull1Overlaps,
                            List<OverlapEvent> pull2Overlaps,
                            List<GapEvent> pull1Gaps,
                            List<GapEvent> pull2Gaps) {
        when(fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(1L, currentFight.getRaidNightDate()))
                .thenReturn(List.of(pull1, pull2, pull3));

        when(overlapEventRepository.findByFightIdOrderByTimestampMs(currentFight.getId()))
                .thenReturn(currentOverlaps);
        when(gapEventRepository.findByFightIdOrderByTimestampMs(currentFight.getId()))
                .thenReturn(currentGaps);

        when(overlapEventRepository.findByFightIdOrderByTimestampMs(pull1.getId()))
                .thenReturn(pull1Overlaps);
        when(overlapEventRepository.findByFightIdOrderByTimestampMs(pull2.getId()))
                .thenReturn(pull2Overlaps);

        when(gapEventRepository.findByFightIdOrderByTimestampMs(pull1.getId()))
                .thenReturn(pull1Gaps);
        when(gapEventRepository.findByFightIdOrderByTimestampMs(pull2.getId()))
                .thenReturn(pull2Gaps);
    }

    private Fight makeFight(Long id, String bossName, LocalDate raidNight, LocalDateTime startTime) {
        Fight f = new Fight();
        f.setId(id);
        f.setTeam(team);
        f.setBossName(bossName);
        f.setRaidNightDate(raidNight);
        f.setStartTime(startTime);
        f.setDurationMs(120000L);
        f.setIsKill(false);
        f.setWclReportCode("ABC123");
        f.setWclFightId(1);
        return f;
    }

    private OverlapEvent makeOverlap(Fight fight, long timestampMs, List<Long> healerIds) {
        OverlapEvent oe = new OverlapEvent();
        oe.setFight(fight);
        oe.setTimestampMs(timestampMs);
        oe.setDamageEventDescription("Breath");
        oe.setHealerIds(healerIds);
        oe.setCooldownsUsed(List.of("Tranquility", "Barrier"));
        oe.setWastedHealing(100000);
        oe.setOverhealTotal(150000);
        return oe;
    }

    private GapEvent makeGap(Fight fight, long timestampMs, String target) {
        GapEvent ge = new GapEvent();
        ge.setFight(fight);
        ge.setTimestampMs(timestampMs);
        ge.setTargetPlayer(target);
        ge.setHpPercentageLow(new BigDecimal("25.00"));
        ge.setSeverity(GapSeverity.SUB_40);
        ge.setResultedInDeath(false);
        return ge;
    }
}
