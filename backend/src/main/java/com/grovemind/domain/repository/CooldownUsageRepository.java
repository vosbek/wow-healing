package com.grovemind.domain.repository;

import com.grovemind.domain.model.CooldownUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CooldownUsageRepository extends JpaRepository<CooldownUsage, Long> {

    List<CooldownUsage> findByFightIdOrderByTimestampMs(Long fightId);
}
