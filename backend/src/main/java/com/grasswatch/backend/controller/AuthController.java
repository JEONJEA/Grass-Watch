package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.AuthDto;
import com.grasswatch.backend.service.AuthService;
import com.grasswatch.backend.service.RateLimitService;
import com.grasswatch.backend.service.OAuthLoginCodeService;
import com.grasswatch.backend.service.OAuth2ProviderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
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
    private final OAuth2ProviderService oauth2ProviderService;
    private final OAuthLoginCodeService oauthLoginCodeService;

    @Value("${app.oauth2.cookie-secure:false}")
    private boolean secureCookie;

    @GetMapping("/oauth2/providers")
    public ResponseEntity<AuthDto.OAuthProvidersResponse> getOAuthProviders() {
        return ResponseEntity.ok(new AuthDto.OAuthProvidersResponse(oauth2ProviderService.getEnabledProviders()));
    }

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

    @PostMapping("/oauth2/exchange")
    public ResponseEntity<AuthDto.TokenResponse> exchangeOAuthCode(
            @RequestBody AuthDto.OAuthCodeExchangeRequest request,
            @CookieValue(value = OAuthLoginCodeService.NONCE_COOKIE_NAME, required = false)
            String nonce,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        try {
            return ResponseEntity.ok(authService.exchangeOAuthCode(request, nonce));
        } finally {
            boolean useSecureCookie = secureCookie || httpRequest.isSecure();
            httpResponse.addHeader(
                    HttpHeaders.SET_COOKIE,
                    oauthLoginCodeService.buildExpiredNonceCookie(useSecureCookie).toString());
        }
    }
}
