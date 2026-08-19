package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TargetGroupRepository extends JpaRepository<TargetGroup, Long> {
    Optional<TargetGroup> findByIdAndOwner(Long id, User owner);
    List<TargetGroup> findAllByOwnerOrderByIdAsc(User owner);
    boolean existsByOwnerAndName(User owner, String name);
    boolean existsByOwnerAndNameAndIdNot(User owner, String name, Long id);
}
