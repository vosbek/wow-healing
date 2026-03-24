package com.grovemind.domain.repository;

import com.grovemind.domain.model.OverlapEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OverlapEventRepository extends JpaRepository<OverlapEvent, Long> {

    List<OverlapEvent> findByFightIdOrderByTimestampMs(Long fightId);
}
