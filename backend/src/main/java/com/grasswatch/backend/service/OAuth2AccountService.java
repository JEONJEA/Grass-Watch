package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.LoginType;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class OAuth2AccountService {

    private final UserRepository userRepository;
    private final OAuth2AccountCreationService accountCreationService;

    public User findOrCreate(String registrationId, OAuth2User oauthUser) {
        LoginType loginType = toLoginType(registrationId);
        Map<String, Object> attributes = oauthUser.getAttributes();
        String providerUserId = extractProviderUserId(loginType, attributes);

        return userRepository.findByLoginTypeAndProviderUserId(loginType, providerUserId)
                .orElseGet(() -> createAfterConcurrentCheck(loginType, providerUserId, extractEmail(loginType, attributes)));
    }

    private User createAfterConcurrentCheck(LoginType loginType, String providerUserId, String email) {
        try {
            return accountCreationService.create(loginType, providerUserId, email);
        } catch (DataIntegrityViolationException exception) {
            return userRepository.findByLoginTypeAndProviderUserId(loginType, providerUserId)
                    .orElseThrow(() -> exception);
        }
    }

    private LoginType toLoginType(String registrationId) {
        return switch (registrationId.toLowerCase()) {
            case "github" -> LoginType.GITHUB;
            case "google" -> LoginType.GOOGLE;
            case "kakao" -> LoginType.KAKAO;
            default -> throw new IllegalArgumentException("지원하지 않는 소셜 로그인입니다: " + registrationId);
        };
    }

    private String extractProviderUserId(LoginType loginType, Map<String, Object> attributes) {
        Object rawId = switch (loginType) {
            case GITHUB, KAKAO -> attributes.get("id");
            case GOOGLE -> attributes.get("sub");
            case LOCAL -> null;
        };
        if (rawId == null || rawId.toString().isBlank()) {
            throw new IllegalArgumentException("소셜 로그인 사용자 ID를 확인할 수 없습니다.");
        }
        return rawId.toString();
    }

    @SuppressWarnings("unchecked")
    private String extractEmail(LoginType loginType, Map<String, Object> attributes) {
        if (loginType != LoginType.KAKAO) {
            Object email = attributes.get("email");
            return email == null ? null : email.toString();
        }

        Object account = attributes.get("kakao_account");
        if (account instanceof Map<?, ?> accountMap) {
            Object email = accountMap.get("email");
            return email == null ? null : email.toString();
        }
        return null;
    }
}
