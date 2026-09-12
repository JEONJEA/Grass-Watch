package com.grasswatch.backend.service;

import com.grasswatch.backend.exception.RateLimitExceededException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;

@Slf4j
@Service
public class RateLimitService {

    private static final DefaultRedisScript<Long> INCREMENT_SCRIPT = new DefaultRedisScript<>("""
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
              redis.call('PEXPIRE', KEYS[1], ARGV[1])
            end
            return current
            """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final boolean enabled;

    @Autowired
    public RateLimitService(StringRedisTemplate redisTemplate,
                            @Value("${app.rate-limit.enabled:true}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.enabled = enabled;
    }

    public RateLimitService(StringRedisTemplate redisTemplate) {
        this(redisTemplate, true);
    }

    public void check(String scope, String identity, int limit, Duration window) {
        if (!enabled) {
            return;
        }

        String key = "rate_limit:" + scope + ":" + hash(identity);
        try {
            Long count = redisTemplate.execute(
                    INCREMENT_SCRIPT,
                    List.of(key),
                    String.valueOf(window.toMillis()));
            if (count != null && count > limit) {
                throw new RateLimitExceededException("요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.");
            }
        } catch (RateLimitExceededException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.warn("Rate limit 저장소를 사용할 수 없어 요청을 허용합니다: {}", exception.getMessage());
        }
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
