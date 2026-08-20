package com.grasswatch.backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CurrentUserProvider {

    /**
     * 현재 JWT 인증 주체에서 사용자 ID를 반환합니다.
     *
     * @return 인증된 사용자의 데이터베이스 ID
     * @throws ResponseStatusException 인증 정보가 없거나 사용자 ID 형식이 잘못된 경우
     */
    public Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw unauthorized();
        }

        String principalName = authentication.getName();
        if (principalName == null || principalName.isBlank()) {
            throw unauthorized();
        }

        try {
            return Long.valueOf(principalName);
        } catch (NumberFormatException exception) {
            throw unauthorized();
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "유효한 사용자 인증 정보가 필요합니다.");
    }
}
