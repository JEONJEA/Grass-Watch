package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TargetGroupRepository extends JpaRepository<TargetGroup, Long> {
    List<TargetGroup> findAllByOwnerOrderByIdAsc(User owner);
    boolean existsByOwnerAndName(User owner, String name);
    boolean existsByOwnerAndNameAndIdNot(User owner, String name, Long id);
}
