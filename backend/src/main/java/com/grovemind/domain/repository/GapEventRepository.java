package com.grovemind.domain.repository;

import com.grovemind.domain.model.GapEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GapEventRepository extends JpaRepository<GapEvent, Long> {

    List<GapEvent> findByFightIdOrderByTimestampMs(Long fightId);
}
