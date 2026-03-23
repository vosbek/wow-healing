package com.grovemind.domain.repository;

import com.grovemind.domain.model.BenchmarkFight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BenchmarkFightRepository extends JpaRepository<BenchmarkFight, Long> {

    List<BenchmarkFight> findByCriteriaId(Long criteriaId);
}
