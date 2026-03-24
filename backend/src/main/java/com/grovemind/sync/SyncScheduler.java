package com.grovemind.sync;

import com.grovemind.domain.model.BenchmarkCriteria;
import com.grovemind.domain.model.Healer;
import com.grovemind.domain.model.Team;
import com.grovemind.domain.repository.BenchmarkCriteriaRepository;
import com.grovemind.domain.repository.HealerRepository;
import com.grovemind.domain.repository.TeamRepository;
import com.grovemind.integration.blizzard.BlizzardClient;
import com.grovemind.integration.raiderio.RaiderIoClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Scheduled sync job that refreshes external data from Blizzard, Raider.io, and WCL.
 * Runs Tuesday and Friday at 6 AM to align with WoW raid reset cadence.
 */
@Component
public class SyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(SyncScheduler.class);

    private final HealerRepository healerRepository;
    private final TeamRepository teamRepository;
    private final BenchmarkCriteriaRepository benchmarkCriteriaRepository;
    private final BlizzardClient blizzardClient;
    private final RaiderIoClient raiderIoClient;

    public SyncScheduler(
            HealerRepository healerRepository,
            TeamRepository teamRepository,
            BenchmarkCriteriaRepository benchmarkCriteriaRepository,
            BlizzardClient blizzardClient,
            RaiderIoClient raiderIoClient) {
        this.healerRepository = healerRepository;
        this.teamRepository = teamRepository;
        this.benchmarkCriteriaRepository = benchmarkCriteriaRepository;
        this.blizzardClient = blizzardClient;
        this.raiderIoClient = raiderIoClient;
    }

    /**
     * Runs Tuesday and Friday at 6 AM.
     * 1. Refresh all healer character data via Blizzard API
     * 2. Refresh raider.io profiles
     * 3. Fetch new WCL reports for the team (future: WCL integration)
     * 4. Fetch new benchmark kills for active benchmark criteria (future: WCL integration)
     */
    @Scheduled(cron = "0 0 6 * * TUE,FRI")
    @Transactional
    public void syncAll() {
        log.info("Starting scheduled sync of all external data");

        List<Healer> allHealers = healerRepository.findAll();
        int blizzardSuccess = 0;
        int raiderIoSuccess = 0;

        // 1. Refresh all healer character data via Blizzard API
        for (Healer healer : allHealers) {
            try {
                blizzardClient.refreshHealer(healer);
                healerRepository.save(healer);
                blizzardSuccess++;
            } catch (Exception e) {
                log.error("Failed to sync Blizzard data for healer {}", healer.getCharacterName(), e);
            }
        }
        log.info("Blizzard sync complete: {}/{} healers updated", blizzardSuccess, allHealers.size());

        // 2. Refresh raider.io profiles
        for (Healer healer : allHealers) {
            try {
                raiderIoClient.refreshHealer(healer);
                healerRepository.save(healer);
                raiderIoSuccess++;
            } catch (Exception e) {
                log.error("Failed to sync Raider.io data for healer {}", healer.getCharacterName(), e);
            }
        }
        log.info("Raider.io sync complete: {}/{} healers updated", raiderIoSuccess, allHealers.size());

        // 3. Fetch new WCL reports for the team
        // TODO: Integrate with WclClient to pull recent reports per team

        // 4. Fetch new benchmark kills for active benchmark criteria
        // TODO: Integrate with WclClient.searchBenchmarkKills for each active criteria

        log.info("Scheduled sync complete");
    }
}
