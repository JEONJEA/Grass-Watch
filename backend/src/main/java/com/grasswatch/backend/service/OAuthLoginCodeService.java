package com.grasswatch.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.Collections;

@Service
@RequiredArgsConstructor
public class OAuthLoginCodeService {

    private static final String KEY_PREFIX = "oauth_login_code:";
    private static final Duration CODE_TTL = Duration.ofMinutes(2);
    public static final String NONCE_COOKIE_NAME = "oauth_login_nonce";
    public static final String EXCHANGE_PATH = "/api/auth/oauth2/exchange";
    private static final String CODE_VALUE_SEPARATOR = "|";
    private static final DefaultRedisScript<String> CONSUME_SCRIPT = new DefaultRedisScript<>("""
            local stored = redis.call('GET', KEYS[1])
            if not stored then
                return nil
            end

            local separator = string.find(stored, ARGV[1], 1, true)
            if not separator then
                return ''
            end

            local storedNonceHash = string.sub(stored, separator + string.len(ARGV[1]))
            if storedNonceHash ~= ARGV[2] then
                return ''
            end

            redis.call('DEL', KEYS[1])
            return string.sub(stored, 1, separator - 1)
            """, String.class);

    private final StringRedisTemplate redisTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    public IssuedLoginCode issue(Long userId) {
        String code = randomUrlSafeValue();
        String nonce = randomUrlSafeValue();
        String value = userId + CODE_VALUE_SEPARATOR + hash(nonce);
        redisTemplate.opsForValue().set(KEY_PREFIX + code, value, CODE_TTL);
        return new IssuedLoginCode(code, nonce);
    }

    public Long consume(String code, String nonce) {
        if (code == null || code.isBlank() || nonce == null || nonce.isBlank()) {
            throw new IllegalArgumentException("소셜 로그인 코드가 없습니다.");
        }

        String key = KEY_PREFIX + code;
        String userId = redisTemplate.execute(
                CONSUME_SCRIPT,
                Collections.singletonList(key),
                CODE_VALUE_SEPARATOR,
                hash(nonce));
        if (userId == null) {
            throw new IllegalArgumentException("만료되었거나 이미 사용된 소셜 로그인 코드입니다.");
        }
        if (userId.isBlank()) {
            throw new IllegalArgumentException("소셜 로그인 코드가 올바르지 않습니다.");
        }

        return Long.valueOf(userId);
    }

    public ResponseCookie buildNonceCookie(String nonce, boolean secure) {
        return ResponseCookie.from(NONCE_COOKIE_NAME, nonce)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(EXCHANGE_PATH)
                .maxAge(CODE_TTL)
                .build();
    }

    public ResponseCookie buildExpiredNonceCookie(boolean secure) {
        return ResponseCookie.from(NONCE_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(EXCHANGE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }

    private String randomUrlSafeValue() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", exception);
        }
    }

    public record IssuedLoginCode(String code, String nonce) {
    }
}
