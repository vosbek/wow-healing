package com.grovemind.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grovemind.analysis.*;
import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalysisController.class)
class AnalysisControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean FightRepository fightRepository;
    @MockitoBean HealingEventRepository healingEventRepository;
    @MockitoBean DamageEventRepository damageEventRepository;
    @MockitoBean CooldownUsageRepository cooldownUsageRepository;
    @MockitoBean OverlapEventRepository overlapEventRepository;
    @MockitoBean GapEventRepository gapEventRepository;
    @MockitoBean HealerRepository healerRepository;
    @MockitoBean HealerProfileRepository healerProfileRepository;
    @MockitoBean OverlapDetector overlapDetector;
    @MockitoBean GapDetector gapDetector;
    @MockitoBean DecisionPointScorer decisionPointScorer;
    @MockitoBean PullTrendService pullTrendService;

    @Test
    void getHeatmap_returnsHeatmapData() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findById(10L)).thenReturn(Optional.of(fight));
        when(healingEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(damageEventRepository.findByFightIdAndSourceIsBossTrue(10L)).thenReturn(Collections.emptyList());
        when(overlapEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/fights/10/heatmap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fightId").value(10))
                .andExpect(jsonPath("$.durationMs").value(300000))
                .andExpect(jsonPath("$.lanes").isArray())
                .andExpect(jsonPath("$.bossEvents").isArray())
                .andExpect(jsonPath("$.phaseMarkers").isArray());
    }

    @Test
    void getHeatmap_notFound_returns404() throws Exception {
        when(fightRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/fights/999/heatmap"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getDecisionPoints_returnsEmptyList() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findById(10L)).thenReturn(Optional.of(fight));
        when(damageEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(cooldownUsageRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(overlapEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(gapEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(decisionPointScorer.score(any(), any(), any(), any(), anyLong())).thenReturn(Collections.emptyList());
        when(pullTrendService.analyzeTrends(any())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/fights/10/decision-points"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getReport_returnsGapOverlapReport() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findById(10L)).thenReturn(Optional.of(fight));
        when(damageEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(healingEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(cooldownUsageRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(overlapEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(gapEventRepository.findByFightIdOrderByTimestampMs(10L)).thenReturn(Collections.emptyList());
        when(pullTrendService.analyzeTrends(any())).thenReturn(Collections.emptyList());
        when(healerProfileRepository.findByFightId(10L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/fights/10/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fightId").value(10))
                .andExpect(jsonPath("$.overlaps").isArray())
                .andExpect(jsonPath("$.gaps").isArray())
                .andExpect(jsonPath("$.healerOpportunities").isArray());
    }

    private Fight buildFight() {
        Team team = new Team();
        team.setId(1L);
        team.setName("Symbiosis");

        Fight fight = new Fight();
        fight.setId(10L);
        fight.setTeam(team);
        fight.setBossName("Queen Ansurek");
        fight.setDifficulty("Mythic");
        fight.setDurationMs(300000L);
        fight.setIsKill(false);
        fight.setStartTime(LocalDateTime.of(2026, 3, 20, 20, 30));
        fight.setRaidNightDate(LocalDate.of(2026, 3, 20));
        fight.setImportStatus(ImportStatus.COMPLETE);
        fight.setWclReportCode("abc123def456");
        fight.setWclFightId(1);
        return fight;
    }
}
