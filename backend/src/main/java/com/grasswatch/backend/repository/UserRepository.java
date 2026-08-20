package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.domain.LoginType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLoginTypeAndProviderUserId(LoginType loginType, String providerUserId);

    Optional<User> findByLoginTypeAndEmail(LoginType loginType, String email);
}
