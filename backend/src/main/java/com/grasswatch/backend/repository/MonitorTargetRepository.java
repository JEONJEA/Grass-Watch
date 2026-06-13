package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MonitorTargetRepository extends JpaRepository<MonitorTarget, Long> {
    List<MonitorTarget> findAllByOwner(User owner);
    List<MonitorTarget> findAllByOwnerOrderByIdAsc(User owner);
    Optional<MonitorTarget> findByIdAndOwner(Long id, User owner);
    Optional<MonitorTarget> findByOwnerAndGithubId(User owner, String githubId);

    long countByGroup(TargetGroup group);

    @Modifying
    @Query("UPDATE MonitorTarget t SET t.group = null WHERE t.group = :group")
    void clearGroupByGroup(@Param("group") TargetGroup group);
}
