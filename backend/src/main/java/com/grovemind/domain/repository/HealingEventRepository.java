package com.grovemind.domain.repository;

import com.grovemind.domain.model.HealingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HealingEventRepository extends JpaRepository<HealingEvent, Long> {

    List<HealingEvent> findByFightIdOrderByTimestampMs(Long fightId);

    List<HealingEvent> findByFightIdAndHealerId(Long fightId, Long healerId);
}
