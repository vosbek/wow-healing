package com.grovemind.api.controller;

import com.grovemind.domain.model.Healer;
import com.grovemind.domain.model.Team;
import com.grovemind.domain.repository.HealerRepository;
import com.grovemind.domain.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TeamController.class)
class TeamControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TeamRepository teamRepository;

    @MockitoBean
    HealerRepository healerRepository;

    @Test
    void getTeam_returnsTeamWithHealers() throws Exception {
        Team team = buildTeam();
        Healer healer = buildHealer(team);
        team.setHealers(List.of(healer));

        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));

        mockMvc.perform(get("/teams/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Symbiosis"))
                .andExpect(jsonPath("$.healers").isArray())
                .andExpect(jsonPath("$.healers[0].characterName").value("Leafweaver"))
                .andExpect(jsonPath("$.healers[0].specName").value("Restoration"));
    }

    @Test
    void getTeam_notFound_returns404() throws Exception {
        when(teamRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/teams/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listTeams_returnsAllTeams() throws Exception {
        Team team = buildTeam();
        team.setHealers(List.of());

        when(teamRepository.findAll()).thenReturn(List.of(team));

        mockMvc.perform(get("/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Symbiosis"));
    }

    @Test
    void createTeam_returnsCreatedTeam() throws Exception {
        Team saved = buildTeam();
        saved.setHealers(List.of());

        when(teamRepository.save(any(Team.class))).thenReturn(saved);

        mockMvc.perform(post("/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Symbiosis","realm":"Sargeras","region":"US"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Symbiosis"));
    }

    @Test
    void addHealer_returnsTeamWithNewHealer() throws Exception {
        Team team = buildTeam();
        team.setHealers(List.of());
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));

        Healer saved = buildHealer(team);
        when(healerRepository.save(any(Healer.class))).thenReturn(saved);

        mockMvc.perform(post("/teams/1/healers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"characterName":"Leafweaver","className":"Druid","specName":"Restoration","itemLevel":630}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.characterName").value("Leafweaver"));
    }

    private Team buildTeam() {
        Team team = new Team();
        team.setId(1L);
        team.setName("Symbiosis");
        team.setRealm("Sargeras");
        team.setRegion("US");
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());
        return team;
    }

    private Healer buildHealer(Team team) {
        Healer healer = new Healer();
        healer.setId(1L);
        healer.setTeam(team);
        healer.setCharacterName("Leafweaver");
        healer.setClassName("Druid");
        healer.setSpecName("Restoration");
        healer.setItemLevel(630);
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());
        return healer;
    }
}
