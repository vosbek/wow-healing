package com.grovemind.domain.repository;

import com.grovemind.domain.model.DamageEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DamageEventRepository extends JpaRepository<DamageEvent, Long> {

    List<DamageEvent> findByFightIdOrderByTimestampMs(Long fightId);

    List<DamageEvent> findByFightIdAndSourceIsBossTrue(Long fightId);

    List<DamageEvent> findByFightIdAndTargetPlayerOrderByTimestampMs(Long fightId, String targetPlayer);
}
