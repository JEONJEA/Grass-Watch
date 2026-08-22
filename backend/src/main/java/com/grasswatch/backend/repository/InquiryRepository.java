package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.Inquiry;
import com.grasswatch.backend.domain.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {
    List<Inquiry> findAllByUserOrderByCreatedAtDesc(User user);

    Optional<Inquiry> findByIdAndUser(Long id, User user);

    @EntityGraph(attributePaths = {"user", "answeredBy"})
    List<Inquiry> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inquiry i where i.id = :id")
    Optional<Inquiry> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inquiry i where i.id = :id and i.user = :user")
    Optional<Inquiry> findByIdAndUserForUpdate(@Param("id") Long id, @Param("user") User user);
}
