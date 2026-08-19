package com.grasswatch.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OAuth2ProviderServiceTest {

    @Test
    void returnsOnlyConfiguredProviders() {
        ClientRegistrationRepository repository = registrationId ->
                "github".equals(registrationId) ? registration("github") : null;

        OAuth2ProviderService service = new OAuth2ProviderService(repository);

        assertEquals(List.of("github"), service.getEnabledProviders());
    }

    private static ClientRegistration registration(String registrationId) {
        return ClientRegistration.withRegistrationId(registrationId)
                .clientId("client-id")
                .clientSecret("client-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("https://example.com/callback")
                .authorizationUri("https://example.com/authorize")
                .tokenUri("https://example.com/token")
                .userInfoUri("https://example.com/user")
                .userNameAttributeName("id")
                .build();
    }
}
