package com.grasswatch.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이어야 합니다.")
        @Size(max = 254, message = "이메일은 254자를 초과할 수 없습니다.")
        private String email;

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(max = 128, message = "비밀번호가 너무 깁니다.")
        private String password;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SignupRequest { // 회원가입DTO
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이어야 합니다.")
        @Size(max = 254, message = "이메일은 254자를 초과할 수 없습니다.")
        private String email;

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(min = 12, max = 64, message = "비밀번호는 12자 이상 64자 이하여야 합니다.")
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

    @Getter
    @AllArgsConstructor
    public static class MeResponse {
        private Long userId;
        private String email;
        private String loginType;
        private List<String> authorities;
        private boolean admin;
    }
}
