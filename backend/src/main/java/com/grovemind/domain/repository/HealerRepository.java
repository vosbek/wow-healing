package com.grovemind.domain.repository;

import com.grovemind.domain.model.Healer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HealerRepository extends JpaRepository<Healer, Long> {

    List<Healer> findByTeamId(Long teamId);
}
