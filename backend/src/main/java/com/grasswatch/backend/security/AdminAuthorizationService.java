package com.grasswatch.backend.security;

import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("adminAuthorization")
@RequiredArgsConstructor
public class AdminAuthorizationService {

    private final UserRepository userRepository;

    public boolean isAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        try {
            Long userId = Long.valueOf(authentication.getName());
            return userRepository.findById(userId)
                    .map(user -> user.getAuthorities() != null
                            && user.getAuthorities().contains("ROLE_ADMIN"))
                    .orElse(false);
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}
