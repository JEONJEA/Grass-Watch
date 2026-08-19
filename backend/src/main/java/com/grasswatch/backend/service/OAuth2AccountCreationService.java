package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.LoginType;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
@RequiredArgsConstructor
public class OAuth2AccountCreationService {

    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public User create(LoginType loginType, String providerUserId, String email) {
        return userRepository.saveAndFlush(User.builder()
                .loginType(loginType)
                .providerUserId(providerUserId)
                .email(email)
                .password(null)
                .authorities(Collections.singleton(new SimpleGrantedAuthority("ROLE_USER").getAuthority()))
                .build());
    }
}
