package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MonitorTargetRepository extends JpaRepository<MonitorTarget, Long> {
    List<MonitorTarget> findAllByOwner(User owner);
    List<MonitorTarget> findAllByOwnerOrderByIdAsc(User owner);
    java.util.Optional<MonitorTarget> findByOwnerAndGithubId(User owner, String githubId);
}
