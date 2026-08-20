package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TargetGroupRepository extends JpaRepository<TargetGroup, Long> {
    interface GroupCountProjection {
        Long getId();
        String getName();
        Long getTargetCount();
    }

    Optional<TargetGroup> findByIdAndOwner(Long id, User owner);
    List<TargetGroup> findAllByOwnerOrderByIdAsc(User owner);
    @Query("""
            SELECT g.id AS id, g.name AS name, COUNT(t.id) AS targetCount
            FROM TargetGroup g
            LEFT JOIN MonitorTarget t ON t.group = g AND t.owner = :owner
            WHERE g.owner = :owner
            GROUP BY g.id, g.name
            ORDER BY g.id
            """)
    List<GroupCountProjection> findAllWithTargetCountByOwner(@Param("owner") User owner);

    boolean existsByOwnerAndName(User owner, String name);
    boolean existsByOwnerAndNameAndIdNot(User owner, String name, Long id);
}
