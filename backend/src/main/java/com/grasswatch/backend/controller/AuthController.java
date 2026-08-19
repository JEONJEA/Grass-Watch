package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.AuthDto;
import com.grasswatch.backend.service.AuthService;
import com.grasswatch.backend.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    @PostMapping("/signup") // 회원가입
    public ResponseEntity<Void> signup(@Valid @RequestBody AuthDto.SignupRequest request,
                                       HttpServletRequest httpRequest) {
        rateLimitService.check("signup", httpRequest.getRemoteAddr(), 5, Duration.ofMinutes(1));
        authService.signup(request);
        return ResponseEntity.ok().build();
    }
    
    // 로그인
    @PostMapping("/login")
    public ResponseEntity<AuthDto.TokenResponse> login(@Valid @RequestBody AuthDto.LoginRequest request,
                                                       HttpServletRequest httpRequest) {
        rateLimitService.check("login", httpRequest.getRemoteAddr(), 10, Duration.ofMinutes(1));
        return ResponseEntity.ok(authService.login(request));
    }
}
