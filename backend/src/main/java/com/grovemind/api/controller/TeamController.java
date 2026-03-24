package com.grovemind.api.controller;

import com.grovemind.api.dto.HealerDto;
import com.grovemind.api.dto.TeamDto;
import com.grovemind.domain.model.Healer;
import com.grovemind.domain.model.Team;
import com.grovemind.domain.repository.HealerRepository;
import com.grovemind.domain.repository.TeamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/teams")
public class TeamController {

    private final TeamRepository teamRepository;
    private final HealerRepository healerRepository;

    public TeamController(TeamRepository teamRepository, HealerRepository healerRepository) {
        this.teamRepository = teamRepository;
        this.healerRepository = healerRepository;
    }

    @GetMapping
    public List<TeamDto> listTeams() {
        return teamRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    public TeamDto getTeam(@PathVariable Long id) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));
        return toDto(team);
    }

    @PostMapping
    public ResponseEntity<TeamDto> createTeam(@RequestBody TeamDto request) {
        Team team = new Team();
        team.setName(request.name());
        team.setRealm(request.realm());
        team.setRegion(request.region());
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());
        team.setHealers(Collections.emptyList());

        Team saved = teamRepository.save(team);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
    }

    @PostMapping("/{id}/healers")
    public ResponseEntity<HealerDto> addHealer(@PathVariable Long id, @RequestBody HealerDto request) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));

        Healer healer = new Healer();
        healer.setTeam(team);
        healer.setCharacterName(request.characterName());
        healer.setClassName(request.className());
        healer.setSpecName(request.specName());
        healer.setItemLevel(request.itemLevel());
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());

        Healer saved = healerRepository.save(healer);
        return ResponseEntity.status(HttpStatus.CREATED).body(toHealerDto(saved));
    }

    private TeamDto toDto(Team team) {
        List<HealerDto> healerDtos = team.getHealers() != null
                ? team.getHealers().stream().map(this::toHealerDto).toList()
                : Collections.emptyList();
        return new TeamDto(team.getId(), team.getName(), team.getRealm(), team.getRegion(), healerDtos);
    }

    private HealerDto toHealerDto(Healer h) {
        return new HealerDto(
                h.getId(),
                h.getCharacterName(),
                h.getClassName(),
                h.getSpecName(),
                h.getItemLevel() != null ? h.getItemLevel() : 0
        );
    }
}
