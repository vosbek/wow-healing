package com.grovemind.domain.repository;

import com.grovemind.domain.model.BenchmarkCriteria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BenchmarkCriteriaRepository extends JpaRepository<BenchmarkCriteria, Long> {

    Optional<BenchmarkCriteria> findByTeamIdAndBossName(Long teamId, String bossName);
}
