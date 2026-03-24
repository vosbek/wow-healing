package com.grovemind.api.controller;

import com.grovemind.domain.model.Fight;
import com.grovemind.domain.model.ImportStatus;
import com.grovemind.domain.model.Team;
import com.grovemind.domain.repository.FightRepository;
import com.grovemind.integration.wcl.WclClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FightController.class)
class FightControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    FightRepository fightRepository;

    @MockitoBean
    WclClient wclClient;

    @Test
    void getFightsByDate_returnsFights() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(1L, LocalDate.of(2026, 3, 20)))
                .thenReturn(List.of(fight));

        mockMvc.perform(get("/teams/1/fights?date=2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bossName").value("Queen Ansurek"))
                .andExpect(jsonPath("$[0].pullNumber").value(1));
    }

    @Test
    void getFightsByBoss_returnsFights() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findByTeam_IdAndBossNameOrderByStartTime(1L, "Queen Ansurek"))
                .thenReturn(List.of(fight));

        mockMvc.perform(get("/teams/1/fights?boss=Queen Ansurek"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bossName").value("Queen Ansurek"));
    }

    @Test
    void getFights_noParams_returns400() throws Exception {
        mockMvc.perform(get("/teams/1/fights"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getFight_returnsDetails() throws Exception {
        Fight fight = buildFight();
        when(fightRepository.findById(10L)).thenReturn(Optional.of(fight));

        mockMvc.perform(get("/fights/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bossName").value("Queen Ansurek"))
                .andExpect(jsonPath("$.isKill").value(false));
    }

    @Test
    void getFight_notFound_returns404() throws Exception {
        when(fightRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/fights/999"))
                .andExpect(status().isNotFound());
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
