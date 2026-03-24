package com.grovemind.domain.repository;

import com.grovemind.domain.model.Fight;
import com.grovemind.domain.model.ImportStatus;
import com.grovemind.domain.model.Team;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class FightRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private FightRepository fightRepository;

    @Test
    void findByTeamIdAndRaidNightDateOrderByStartTime() {
        Team team = new Team();
        team.setName("Mythic Raiders");
        team.setRealm("Area 52");
        team.setRegion("US");
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());
        team = teamRepository.save(team);

        LocalDate raidDate = LocalDate.of(2026, 3, 20);
        LocalDateTime base = LocalDateTime.of(2026, 3, 20, 20, 0, 0);

        Fight fight1 = buildFight(team, "Ulgrax", raidDate, base.plusMinutes(60), 1);
        Fight fight2 = buildFight(team, "Broodtwister", raidDate, base.plusMinutes(15), 2);
        Fight fight3 = buildFight(team, "Sikran", raidDate, base.plusMinutes(30), 3);

        fightRepository.save(fight1);
        fightRepository.save(fight2);
        fightRepository.save(fight3);

        List<Fight> results = fightRepository.findByTeam_IdAndRaidNightDateOrderByStartTime(team.getId(), raidDate);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getStartTime()).isEqualTo(base.plusMinutes(15));
        assertThat(results.get(1).getStartTime()).isEqualTo(base.plusMinutes(30));
        assertThat(results.get(2).getStartTime()).isEqualTo(base.plusMinutes(60));
    }

    private Fight buildFight(Team team, String bossName, LocalDate raidDate, LocalDateTime startTime, int fightId) {
        Fight fight = new Fight();
        fight.setTeam(team);
        fight.setWclReportCode("abc123");
        fight.setWclFightId(fightId);
        fight.setBossName(bossName);
        fight.setDurationMs(300_000L);
        fight.setIsKill(true);
        fight.setStartTime(startTime);
        fight.setRaidNightDate(raidDate);
        fight.setImportStatus(ImportStatus.COMPLETE);
        fight.setCreatedAt(LocalDateTime.now());
        return fight;
    }
}
