package com.grovemind.sync;

import com.grovemind.domain.model.BenchmarkCriteria;
import com.grovemind.domain.model.BenchmarkFight;
import com.grovemind.domain.model.Healer;
import com.grovemind.domain.model.Team;
import com.grovemind.domain.repository.BenchmarkCriteriaRepository;
import com.grovemind.domain.repository.BenchmarkFightRepository;
import com.grovemind.domain.repository.HealerRepository;
import com.grovemind.domain.repository.TeamRepository;
import com.grovemind.integration.blizzard.BlizzardClient;
import com.grovemind.integration.raiderio.RaiderIoClient;
import com.grovemind.integration.wcl.WclClient;
import com.grovemind.integration.wcl.dto.WclReportResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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
    private final BenchmarkFightRepository benchmarkFightRepository;
    private final BlizzardClient blizzardClient;
    private final RaiderIoClient raiderIoClient;
    private final WclClient wclClient;

    public SyncScheduler(
            HealerRepository healerRepository,
            TeamRepository teamRepository,
            BenchmarkCriteriaRepository benchmarkCriteriaRepository,
            BenchmarkFightRepository benchmarkFightRepository,
            BlizzardClient blizzardClient,
            RaiderIoClient raiderIoClient,
            WclClient wclClient) {
        this.healerRepository = healerRepository;
        this.teamRepository = teamRepository;
        this.benchmarkCriteriaRepository = benchmarkCriteriaRepository;
        this.benchmarkFightRepository = benchmarkFightRepository;
        this.blizzardClient = blizzardClient;
        this.raiderIoClient = raiderIoClient;
        this.wclClient = wclClient;
    }

    /**
     * Runs Tuesday and Friday at 6 AM.
     * 1. Refresh all healer character data via Blizzard API
     * 2. Refresh raider.io profiles
     * 3. Fetch new WCL reports for the team
     * 4. Fetch new benchmark kills for active benchmark criteria
     */
    @Scheduled(cron = "0 0 6 * * TUE,FRI")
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

        // 3. Fetch new WCL reports for each team
        syncWclReports();

        // 4. Fetch new benchmark kills for active benchmark criteria
        syncBenchmarkKills();

        log.info("Scheduled sync complete");
    }

    /**
     * Iterate all teams and import any recent WCL reports available for them.
     * Each team's healers may have report codes to import; for now we trigger
     * importReport per team so the WclClient can discover new fights.
     */
    private void syncWclReports() {
        List<Team> teams = teamRepository.findAll();
        int reportsImported = 0;

        for (Team team : teams) {
            try {
                // WCL does not provide a "reports by guild" query in v2 without a guild ID.
                // For now, log the intent. A future enhancement should store recent report codes
                // on the Team entity or accept them via a webhook/manual import.
                log.info("WCL report sync for team '{}' (id={}) — " +
                        "automatic guild-based report discovery not yet implemented; " +
                        "use manual import via WclClient.importReport(reportCode)",
                        team.getName(), team.getId());
            } catch (Exception e) {
                log.error("Failed to sync WCL reports for team '{}'", team.getName(), e);
            }
        }
        log.info("WCL report sync complete: {} reports imported across {} teams",
                reportsImported, teams.size());
    }

    /**
     * For each active benchmark criteria, search WCL for matching kills
     * and persist any new BenchmarkFight results.
     */
    private void syncBenchmarkKills() {
        List<BenchmarkCriteria> allCriteria = benchmarkCriteriaRepository.findAll();
        int totalKillsFetched = 0;

        for (BenchmarkCriteria criteria : allCriteria) {
            try {
                List<BenchmarkFight> kills = wclClient.searchBenchmarkKills(criteria);
                for (BenchmarkFight kill : kills) {
                    benchmarkFightRepository.save(kill);
                    totalKillsFetched++;
                }
                log.info("Fetched {} benchmark kills for criteria: boss={}, difficulty={}",
                        kills.size(), criteria.getBossName(), criteria.getDifficulty());
            } catch (Exception e) {
                log.error("Failed to fetch benchmark kills for criteria id={}, boss={}",
                        criteria.getId(), criteria.getBossName(), e);
            }
        }
        log.info("Benchmark kills sync complete: {} kills fetched across {} criteria",
                totalKillsFetched, allCriteria.size());
    }
}
