package com.grasswatch.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenProviderTest {

    @Test
    void rejectsInvalidBase64Secret() {
        TokenProvider provider = new TokenProvider("%%%not-base64%%%", 60);

        assertThrows(IllegalStateException.class, provider::afterPropertiesSet);
    }

    @Test
    void rejectsSecretShorterThan256Bits() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);
        TokenProvider provider = new TokenProvider(shortSecret, 60);

        assertThrows(IllegalStateException.class, provider::afterPropertiesSet);
    }

    @Test
    void rejectsNonPositiveValidity() {
        String validSecret = Base64.getEncoder().encodeToString(new byte[32]);

        assertThrows(IllegalStateException.class, () -> new TokenProvider(validSecret, 0));
    }

    @Test
    void rejectsValidityThatOverflowsMilliseconds() {
        String validSecret = Base64.getEncoder().encodeToString(new byte[32]);

        assertThrows(IllegalStateException.class, () -> new TokenProvider(validSecret, Long.MAX_VALUE));
    }

    @Test
    void createsAndValidatesTokenWithValidSecret() {
        String validSecret = Base64.getEncoder().encodeToString(new byte[32]);
        TokenProvider provider = new TokenProvider(validSecret, 60);
        provider.afterPropertiesSet();

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "audit@example.com",
                "",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        String token = provider.createToken(authentication);

        assertTrue(provider.validateToken(token));
        assertEquals("audit@example.com", provider.getAuthentication(token).getName());
    }
}
