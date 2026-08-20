package com.grasswatch.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheInvalidationService {

    private static final String USER_TARGETS_PREFIX = "user_targets:";
    private final StringRedisTemplate redisTemplate;

    public void evictUserTargetsAfterCommit(Long userId) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict(userId);
                }
            });
            return;
        }
        evict(userId);
    }

    private void evict(Long userId) {
        try {
            redisTemplate.delete(USER_TARGETS_PREFIX + userId);
        } catch (RuntimeException exception) {
            log.warn("타깃 목록 캐시 무효화 실패 (userId: {}): {}", userId, exception.getMessage());
        }
    }
}
