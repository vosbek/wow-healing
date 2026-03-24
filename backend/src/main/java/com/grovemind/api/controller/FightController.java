package com.grovemind.api.controller;

import com.grovemind.api.dto.FightSummaryDto;
import com.grovemind.api.dto.ImportRequestDto;
import com.grovemind.domain.model.Fight;
import com.grovemind.domain.repository.FightRepository;
import com.grovemind.integration.wcl.WclClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class FightController {

    private final FightRepository fightRepository;
    private final WclClient wclClient;

    public FightController(FightRepository fightRepository, WclClient wclClient) {
        this.fightRepository = fightRepository;
        this.wclClient = wclClient;
    }

    @GetMapping("/teams/{teamId}/fights")
    public List<FightSummaryDto> getFights(@PathVariable Long teamId,
                                           @RequestParam(required = false) String date,
                                           @RequestParam(required = false) String boss) {
        List<Fight> fights;
        if (date != null) {
            LocalDate raidDate = LocalDate.parse(date);
            fights = fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(teamId, raidDate);
        } else if (boss != null) {
            fights = fightRepository.findByTeam_IdAndBossNameOrderByStartTime(teamId, boss);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Either 'date' or 'boss' query parameter is required");
        }

        // Assign pull numbers: sequential per boss within the result set
        AtomicInteger pullCounter = new AtomicInteger(0);
        String[] lastBoss = {null};
        return fights.stream().map(f -> {
            if (!f.getBossName().equals(lastBoss[0])) {
                pullCounter.set(0);
                lastBoss[0] = f.getBossName();
            }
            return toDto(f, pullCounter.incrementAndGet());
        }).toList();
    }

    @GetMapping("/fights/{fightId}")
    public FightSummaryDto getFight(@PathVariable Long fightId) {
        Fight fight = fightRepository.findById(fightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fight not found"));
        return toDto(fight, 0);
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importReport(@RequestBody ImportRequestDto request) {
        // Trigger the WCL import asynchronously by importing the report metadata first
        var report = wclClient.importReport(request.reportCode());

        // Import all fights from the report
        var importedFights = report.fights().stream()
                .map(wclFight -> wclClient.importFight(request.reportCode(), wclFight.id(), request.teamId()))
                .map(f -> toDto(f, 0))
                .toList();

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "status", "IMPORTING",
                "reportCode", request.reportCode(),
                "fightsImported", importedFights.size(),
                "fights", importedFights
        ));
    }

    private FightSummaryDto toDto(Fight f, int pullNumber) {
        return new FightSummaryDto(
                f.getId(),
                f.getBossName(),
                f.getDifficulty(),
                f.getDurationMs(),
                f.getIsKill(),
                f.getStartTime().toString(),
                f.getRaidNightDate().toString(),
                f.getImportStatus().name(),
                pullNumber
        );
    }
}
