package com.grovemind.domain.repository;

import com.grovemind.domain.model.BenchmarkAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BenchmarkAnalysisRepository extends JpaRepository<BenchmarkAnalysis, Long> {

    Optional<BenchmarkAnalysis> findByCriteriaId(Long criteriaId);
}
