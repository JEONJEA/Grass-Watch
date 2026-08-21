package com.grasswatch.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class OAuth2ClientRegistrationConfig {

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${GITHUB_CLIENT_ID:}") String githubClientId,
            @Value("${GITHUB_CLIENT_SECRET:}") String githubClientSecret,
            @Value("${GOOGLE_CLIENT_ID:}") String googleClientId,
            @Value("${GOOGLE_CLIENT_SECRET:}") String googleClientSecret,
            @Value("${KAKAO_CLIENT_ID:}") String kakaoClientId,
            @Value("${KAKAO_CLIENT_SECRET:}") String kakaoClientSecret,
            @Value("${app.frontend-url:http://localhost:3000}") String frontendUrl) {
        Map<String, ClientRegistration> registrations = new LinkedHashMap<>();
        String redirectUri = frontendUrl.replaceAll("/$", "")
                + "/login/oauth2/code/{registrationId}";

        if (StringUtils.hasText(githubClientId) && StringUtils.hasText(githubClientSecret)) {
            registrations.put("github", CommonOAuth2Provider.GITHUB.getBuilder("github")
                    .clientId(githubClientId)
                    .clientSecret(githubClientSecret)
                    .scope("read:user", "user:email")
                    .redirectUri(redirectUri)
                    .build());
        }

        if (StringUtils.hasText(googleClientId) && StringUtils.hasText(googleClientSecret)) {
            registrations.put("google", CommonOAuth2Provider.GOOGLE.getBuilder("google")
                    .clientId(googleClientId)
                    .clientSecret(googleClientSecret)
                    .scope("openid", "profile", "email")
                    .redirectUri(redirectUri)
                    .build());
        }

        if (StringUtils.hasText(kakaoClientId)) {
            ClientRegistration.Builder kakao = ClientRegistration.withRegistrationId("kakao")
                    .clientId(kakaoClientId)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri(redirectUri)
                    .scope("account_email", "profile_nickname", "profile_image")
                    .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                    .tokenUri("https://kauth.kakao.com/oauth/token")
                    .userInfoUri("https://kapi.kakao.com/v2/user/me")
                    .userNameAttributeName("id")
                    .clientName("Kakao");

            if (StringUtils.hasText(kakaoClientSecret)) {
                kakao.clientSecret(kakaoClientSecret)
                        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
            } else {
                kakao.clientAuthenticationMethod(ClientAuthenticationMethod.NONE);
            }
            registrations.put("kakao", kakao.build());
        }

        return registrations::get;
    }
}
