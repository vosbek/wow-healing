package com.grovemind.domain.repository;

import com.grovemind.domain.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class HealingEventRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private HealerRepository healerRepository;

    @Autowired
    private FightRepository fightRepository;

    @Autowired
    private HealingEventRepository healingEventRepository;

    @Test
    void findByFightIdOrderByTimestampMs() {
        Team team = new Team();
        team.setName("Healing Test Team");
        team.setRealm("Illidan");
        team.setRegion("US");
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());
        team = teamRepository.save(team);

        Healer healer = new Healer();
        healer.setTeam(team);
        healer.setCharacterName("Luminos");
        healer.setClassName("Priest");
        healer.setSpecName("Holy");
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());
        healer = healerRepository.save(healer);

        Fight fight = new Fight();
        fight.setTeam(team);
        fight.setWclReportCode("test001");
        fight.setWclFightId(1);
        fight.setBossName("Gallywix");
        fight.setDurationMs(240_000L);
        fight.setIsKill(true);
        fight.setStartTime(LocalDateTime.of(2026, 3, 21, 21, 0, 0));
        fight.setRaidNightDate(LocalDate.of(2026, 3, 21));
        fight.setImportStatus(ImportStatus.COMPLETE);
        fight.setCreatedAt(LocalDateTime.now());
        fight = fightRepository.save(fight);

        long[] timestamps = {5000L, 1000L, 3000L, 9000L, 7000L};
        for (long ts : timestamps) {
            HealingEvent event = new HealingEvent();
            event.setFight(fight);
            event.setHealer(healer);
            event.setTargetPlayer("Tank1");
            event.setSpellId(12345);
            event.setSpellName("Flash Heal");
            event.setEventType(EventType.direct_heal);
            event.setTimestampMs(ts);
            event.setAmount(5000);
            event.setOverheal(0);
            event.setIsCooldown(false);
            healingEventRepository.save(event);
        }

        List<HealingEvent> results = healingEventRepository.findByFightIdOrderByTimestampMs(fight.getId());

        assertThat(results).hasSize(5);
        assertThat(results.get(0).getTimestampMs()).isEqualTo(1000L);
        assertThat(results.get(1).getTimestampMs()).isEqualTo(3000L);
        assertThat(results.get(2).getTimestampMs()).isEqualTo(5000L);
        assertThat(results.get(3).getTimestampMs()).isEqualTo(7000L);
        assertThat(results.get(4).getTimestampMs()).isEqualTo(9000L);
    }
}
