package com.grasswatch.backend.dto;

import lombok.*;

import java.util.List;

public class AuthDto {

    @Getter
    @AllArgsConstructor
    public static class OAuthProvidersResponse {
        private List<String> providers;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class OAuthCodeExchangeRequest {
        private String code;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LoginRequest { // 로그인DTO
        private String email;
        private String password;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SignupRequest { // 회원가입DTO
        private String email;
        private String password;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TokenResponse {
        private String token;
        private Long userId;
        private String email;
        private String loginType;
    }
}
