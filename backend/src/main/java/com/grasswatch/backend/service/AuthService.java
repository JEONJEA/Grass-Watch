package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.LoginType;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.AuthDto;
import com.grasswatch.backend.exception.DuplicateResourceException;
import com.grasswatch.backend.repository.UserRepository;
import com.grasswatch.backend.security.TokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final AuthenticationManagerBuilder authenticationManagerBuilder;
    private final OAuthLoginCodeService oauthLoginCodeService;

    @Transactional
    public void signup(AuthDto.SignupRequest request) {
        String email = normalizeEmail(request.getEmail());
        validateBcryptLength(request.getPassword());
        if (userRepository.findByLoginTypeAndEmail(LoginType.LOCAL, email).isPresent()) {
            throw new DuplicateResourceException("이미 가입되어 있는 유저입니다.");
        }

        User user = User.builder()
                .email(email)
                .loginType(LoginType.LOCAL)
                .providerUserId(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .authorities(Collections.singleton("ROLE_USER"))
                .build();

        userRepository.save(user);
    }

    @Transactional
    public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(email, request.getPassword());

        Authentication authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);
        User user = userRepository.findByLoginTypeAndEmail(LoginType.LOCAL, email)
                .orElseThrow(() -> new IllegalArgumentException("사용자 정보를 찾을 수 없습니다."));

        String jwt = tokenProvider.createToken(user.getId(), authentication.getAuthorities());

        return AuthDto.TokenResponse.builder()
                .token(jwt)
                .userId(user.getId())
                .email(user.getEmail())
                .loginType(user.getLoginType().name())
                .build();
    }

    @Transactional
    public AuthDto.TokenResponse exchangeOAuthCode(AuthDto.OAuthCodeExchangeRequest request, String nonce) {
        Long userId = oauthLoginCodeService.consume(request.getCode(), nonce);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("소셜 로그인 사용자를 찾을 수 없습니다."));

        String jwt = tokenProvider.createToken(
                user.getId(),
                user.getAuthorities().stream().map(SimpleGrantedAuthority::new).toList());

        return AuthDto.TokenResponse.builder()
                .token(jwt)
                .userId(user.getId())
                .email(user.getEmail())
                .loginType(user.getLoginType().name())
                .build();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateBcryptLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("비밀번호는 UTF-8 기준 72바이트를 초과할 수 없습니다.");
        }
    }
}
