package com.grovemind.domain.repository;

import com.grovemind.domain.model.Fight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FightRepository extends JpaRepository<Fight, Long> {

    List<Fight> findByTeam_IdAndRaidNightDateOrderByStartTime(Long teamId, LocalDate date);

    List<Fight> findByTeam_IdAndBossNameOrderByStartTime(Long teamId, String bossName);
}
