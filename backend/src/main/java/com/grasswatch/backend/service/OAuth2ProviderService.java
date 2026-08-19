package com.grasswatch.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OAuth2ProviderService {

    private static final List<String> SUPPORTED_PROVIDERS = List.of("github", "google", "kakao");

    private final ClientRegistrationRepository clientRegistrationRepository;

    public List<String> getEnabledProviders() {
        return SUPPORTED_PROVIDERS.stream()
                .filter(provider -> clientRegistrationRepository.findByRegistrationId(provider) != null)
                .toList();
    }
}
