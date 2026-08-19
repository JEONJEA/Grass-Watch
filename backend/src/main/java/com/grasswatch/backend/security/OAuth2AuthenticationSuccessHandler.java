package com.grasswatch.backend.security;

import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.service.OAuth2AccountService;
import com.grasswatch.backend.service.OAuthLoginCodeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2AccountService oauth2AccountService;
    private final OAuthLoginCodeService oauthLoginCodeService;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Value("${app.oauth2.cookie-secure:false}")
    private boolean secureCookie;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        try {
            clearOAuthSession(request);

            if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
                throw new IllegalStateException("OAuth2 인증 정보를 확인할 수 없습니다.");
            }
            OAuth2User oauthUser = oauthToken.getPrincipal();

            User user = oauth2AccountService.findOrCreate(oauthToken.getAuthorizedClientRegistrationId(), oauthUser);
            OAuthLoginCodeService.IssuedLoginCode issuedCode = oauthLoginCodeService.issue(user.getId());

            boolean useSecureCookie = secureCookie || request.isSecure();
            response.addHeader(
                    HttpHeaders.SET_COOKIE,
                    oauthLoginCodeService.buildNonceCookie(issuedCode.nonce(), useSecureCookie).toString());

            String redirectUrl = frontendUrl + "/login/oauth2/callback?code=" + issuedCode.code();
            response.sendRedirect(redirectUrl);
        } catch (RuntimeException exception) {
            log.error("OAuth 로그인 성공 후 계정 처리에 실패했습니다.", exception);
            if (!response.isCommitted()) {
                response.addHeader(
                        HttpHeaders.SET_COOKIE,
                        oauthLoginCodeService.buildExpiredNonceCookie(secureCookie || request.isSecure()).toString());
                response.sendRedirect(frontendUrl + "/login?oauth2Error=true");
            } else {
                throw exception;
            }
        } finally {
            clearOAuthSession(request);
        }
    }

    private void clearOAuthSession(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        try {
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
        } catch (IllegalStateException ignored) {
            // The session may already have been invalidated by the first cleanup pass.
        }
    }
}
