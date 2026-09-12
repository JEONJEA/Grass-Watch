package com.grasswatch.backend.service;

import com.grasswatch.backend.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock StringRedisTemplate redisTemplate;

    @Test
    void rejectsRequestsOverTheLimit() {
        when(redisTemplate.execute(any(), anyList(), anyString())).thenReturn(11L);
        RateLimitService service = new RateLimitService(redisTemplate);

        assertThrows(RateLimitExceededException.class,
                () -> service.check("login", "127.0.0.1", 10, Duration.ofMinutes(1)));
    }

    @Test
    void failsOpenWhenRedisIsUnavailable() {
        when(redisTemplate.execute(any(), anyList(), anyString()))
                .thenThrow(new org.springframework.data.redis.RedisConnectionFailureException("offline"));
        RateLimitService service = new RateLimitService(redisTemplate);

        assertDoesNotThrow(() -> service.check("login", "127.0.0.1", 10, Duration.ofMinutes(1)));
    }

    @Test
    void skipsRateLimitChecksWhenDisabledForLoadTesting() {
        RateLimitService service = new RateLimitService(redisTemplate, false);

        assertDoesNotThrow(() -> service.check("target-list", "user-1", 60, Duration.ofMinutes(1)));
        verifyNoInteractions(redisTemplate);
    }
}
