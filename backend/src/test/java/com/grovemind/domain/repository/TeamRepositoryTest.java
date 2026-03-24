package com.grovemind.domain.repository;

import com.grovemind.domain.model.Team;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class TeamRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private TeamRepository teamRepository;

    @Test
    void saveAndFindById() {
        Team team = new Team();
        team.setName("Progression Team");
        team.setRealm("Stormrage");
        team.setRegion("US");
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());

        Team saved = teamRepository.save(team);
        assertThat(saved.getId()).isNotNull();

        Optional<Team> found = teamRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Progression Team");
        assertThat(found.get().getRealm()).isEqualTo("Stormrage");
        assertThat(found.get().getRegion()).isEqualTo("US");
    }
}
