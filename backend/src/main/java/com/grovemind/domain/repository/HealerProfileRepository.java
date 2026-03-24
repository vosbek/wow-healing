package com.grovemind.domain.repository;

import com.grovemind.domain.model.HealerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HealerProfileRepository extends JpaRepository<HealerProfile, Long> {

    Optional<HealerProfile> findByHealerIdAndFightId(Long healerId, Long fightId);

    List<HealerProfile> findByFightId(Long fightId);
}
