package com.grasswatch.backend.service;

import com.grasswatch.backend.client.ExternalApiClient;
import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.dto.SolvedGrassData;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorTargetService {

    private final MonitorTargetRepository monitorTargetRepository;
    private final UserRepository userRepository;
    private final ExternalApiClient externalApiClient;
    private final RedisTemplate<String, Object> redisTemplate;

    // === Redis 캐시 설정 ===
    private static final String USER_TARGETS_PREFIX = "user_targets:";
    private static final long USER_TARGETS_TTL_MINUTES = 30;

    @Transactional
    public Mono<Void> addTarget(MonitorTargetDto.Request request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        String name = request.getName() != null ? request.getName().trim() : "";
        String githubId = normalizeId(request.getGithubId());
        String solvedId = normalizeId(request.getSolvedId());

        // 최소 하나의 ID는 필수
        if (githubId == null && solvedId == null) {
            return Mono.error(new IllegalArgumentException("GitHub ID 또는 Solved.ac ID 중 하나는 반드시 입력해야 합니다."));
        }

        return Mono.justOrEmpty(userRepository.findByEmail(email))
                .switchIfEmpty(Mono.error(new RuntimeException("사용자를 찾을 수 없습니다.")))
                .flatMap(user -> {
                    Mono<Void> githubValidation = (githubId != null) ?
                            externalApiClient.validateGithubId(githubId) : Mono.empty();

                    Mono<Void> solvedValidation = (solvedId != null) ?
                            externalApiClient.validateSolvedAcId(solvedId) : Mono.empty();

                    final String finalGithubId = githubId;
                    final String finalSolvedId = solvedId;

                    return Mono.when(githubValidation, solvedValidation)
                            .then(Mono.fromCallable(() -> {
                                MonitorTarget target = MonitorTarget.builder()
                                        .name(name)
                                        .githubId(finalGithubId)
                                        .solvedId(finalSolvedId)
                                        .owner(user)
                                        .build();
                                return monitorTargetRepository.save(target);
                            }))
                            .doOnSuccess(saved -> evictUserTargetsCache(email))
                            .then();
                });
    }

    @Transactional(readOnly = true)
    public Mono<List<MonitorTargetDto.Response>> getTargets() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("사용자를 찾을 수 없습니다."));

        // Layer 2: DB 타겟 목록을 Redis에서 우선 조회 (Look-aside)
        List<MonitorTarget> targets = getTargetsFromCacheOrDb(email, user);

        return Flux.fromIterable(targets)
                .flatMapSequential(target -> {
                    Mono<Boolean> githubPlanted = target.getGithubId() != null ? 
                            externalApiClient.checkGithubGrass(target.getGithubId()) : Mono.just(false);
                    
                    Mono<Boolean> solvedPlanted = target.getSolvedId() != null ? 
                            externalApiClient.checkSolvedAcGrass(target.getSolvedId()) : Mono.just(false);

                    return Mono.zip(githubPlanted, solvedPlanted)
                            .map(tuple -> MonitorTargetDto.Response.builder()
                                    .id(target.getId())
                                    .name(target.getName())
                                    .githubId(target.getGithubId())
                                    .solvedId(target.getSolvedId())
                                    .githubPlanted(tuple.getT1())
                                    .solvedPlanted(tuple.getT2())
                                    .planted(tuple.getT1() || tuple.getT2()) // 하위호환
                                    .build());
                })
                .collectList();
    }

    @Transactional(readOnly = true)
    public Mono<MonitorTargetDto.DetailResponse> getTargetDetail(String idOrHandle) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("사용자를 찾을 수 없습니다."));

        MonitorTarget target = null;
        try {
            Long numericId = Long.parseLong(idOrHandle);
            target = monitorTargetRepository.findById(numericId).orElse(null);
        } catch (NumberFormatException ignored) {
        }

        if (target == null) {
            target = monitorTargetRepository.findByOwnerAndGithubId(user, idOrHandle)
                    .orElseThrow(() -> new RuntimeException("대상을 찾을 수 없습니다: " + idOrHandle));
        }

        final MonitorTarget finalTarget = target;

        Mono<Map<String, Object>> solvedAcInfoMono = (finalTarget.getSolvedId() != null && !finalTarget.getSolvedId().isEmpty()) ?
                externalApiClient.getSolvedAcUserInfo(finalTarget.getSolvedId())
                        .defaultIfEmpty(Collections.emptyMap()) : Mono.just(Collections.emptyMap());

        Mono<List<SolvedGrassData>> solvedGrassMono = (finalTarget.getSolvedId() != null && !finalTarget.getSolvedId().isEmpty()) ?
                externalApiClient.fetchSolvedGrass(finalTarget.getSolvedId())
                        .defaultIfEmpty(Collections.emptyList()) : Mono.just(Collections.emptyList());

        return Mono.zip(solvedAcInfoMono, solvedGrassMono)
                .map(tuple -> MonitorTargetDto.DetailResponse.builder()
                        .id(finalTarget.getId())
                        .name(finalTarget.getName())
                        .githubId(finalTarget.getGithubId())
                        .solvedId(finalTarget.getSolvedId())
                        .solvedAcInfo(tuple.getT1())
                        .solvedGrass(tuple.getT2())
                        .build());
    }

    @Transactional
    public Mono<Void> updateTarget(Long id, MonitorTargetDto.Request request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        String name = request.getName() != null ? request.getName().trim() : "";
        String githubId = normalizeId(request.getGithubId());
        String solvedId = normalizeId(request.getSolvedId());

        // 최소 하나의 ID는 필수
        if (githubId == null && solvedId == null) {
            return Mono.error(new IllegalArgumentException("GitHub ID 또는 Solved.ac ID 중 하나는 반드시 입력해야 합니다."));
        }

        return Mono.fromCallable(() -> monitorTargetRepository.findById(id))
                .flatMap(optionalTarget -> {
                    MonitorTarget target = optionalTarget.orElseThrow(() -> new RuntimeException("대상을 찾을 수 없습니다."));
                    if (!target.getOwner().getEmail().equals(email)) {
                        return Mono.error(new RuntimeException("수정 권한이 없습니다."));
                    }

                    // 변경된 ID만 유효성 검증
                    boolean githubChanged = githubId != null
                            && !githubId.equals(target.getGithubId());
                    boolean solvedChanged = solvedId != null
                            && !solvedId.equals(target.getSolvedId());

                    Mono<Void> githubValidation = githubChanged
                            ? externalApiClient.validateGithubId(githubId) : Mono.empty();
                    Mono<Void> solvedValidation = solvedChanged
                            ? externalApiClient.validateSolvedAcId(solvedId) : Mono.empty();

                    final String finalGithubId = githubId;
                    final String finalSolvedId = solvedId;

                    return Mono.when(githubValidation, solvedValidation)
                            .then(Mono.fromCallable(() -> {
                                target.setName(name);
                                target.setGithubId(finalGithubId);
                                target.setSolvedId(finalSolvedId);
                                return monitorTargetRepository.save(target);
                            }))
                            .doOnSuccess(saved -> evictUserTargetsCache(email))
                            .then();
                });
    }

    @Transactional
    public Mono<Void> deleteTarget(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return Mono.fromCallable(() -> monitorTargetRepository.findById(id))
                .flatMap(optionalTarget -> {
                    MonitorTarget target = optionalTarget.orElseThrow(() -> new RuntimeException("대상을 찾을 수 없습니다."));
                    if (!target.getOwner().getEmail().equals(email)) {
                        return Mono.error(new RuntimeException("삭제 권한이 없습니다."));
                    }
                    monitorTargetRepository.delete(target);
                    evictUserTargetsCache(email);
                    return Mono.empty();
                }).then();
    }

    // ========== Redis 캐시 헬퍼 메서드 ==========

    /**
     * Redis에서 타겟 목록을 조회하고, 없으면 DB에서 가져와 캐싱합니다. (Look-aside)
     * MonitorTarget 엔티티의 @ManyToOne(LAZY) 직렬화 문제를 방지하기 위해
     * 간소화된 Map 형태로 저장합니다.
     */
    @SuppressWarnings("unchecked")
    private List<MonitorTarget> getTargetsFromCacheOrDb(String email, User user) {
        String key = USER_TARGETS_PREFIX + email;

        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                log.debug("타겟 목록 캐시 히트 (email: {})", email);
                List<Map<String, Object>> rawList = (List<Map<String, Object>>) cached;
                List<MonitorTarget> targets = new ArrayList<>();
                for (Map<String, Object> item : rawList) {
                    MonitorTarget target = MonitorTarget.builder()
                            .id(item.get("id") instanceof Number ? ((Number) item.get("id")).longValue() : null)
                            .name((String) item.get("name"))
                            .githubId((String) item.get("githubId"))
                            .solvedId((String) item.get("solvedId"))
                            .build();
                    targets.add(target);
                }
                return targets;
            }
        } catch (Exception e) {
            log.warn("타겟 목록 Redis 캐시 조회 실패 (email: {}): {}", email, e.getMessage());
        }

        // Cache Miss: DB에서 조회
        log.debug("타겟 목록 캐시 미스 → DB 조회 (email: {})", email);
        List<MonitorTarget> targets = monitorTargetRepository.findAllByOwnerOrderByIdAsc(user);

        // 엔티티를 간소화된 Map으로 변환하여 Redis에 저장 (LAZY 직렬화 문제 방지)
        try {
            List<Map<String, Object>> cacheData = new ArrayList<>();
            for (MonitorTarget t : targets) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", t.getId());
                item.put("name", t.getName());
                item.put("githubId", t.getGithubId());
                item.put("solvedId", t.getSolvedId());
                cacheData.add(item);
            }
            redisTemplate.opsForValue().set(key, cacheData, USER_TARGETS_TTL_MINUTES, TimeUnit.MINUTES);
            log.debug("타겟 목록 캐시 저장 (email: {}, count: {})", email, targets.size());
        } catch (Exception e) {
            log.warn("타겟 목록 Redis 캐시 저장 실패 (email: {}): {}", email, e.getMessage());
        }

        return targets;
    }

    /**
     * 사용자의 타겟 목록 캐시를 무효화합니다.
     */
    private void evictUserTargetsCache(String email) {
        try {
            String key = USER_TARGETS_PREFIX + email;
            redisTemplate.delete(key);
            log.debug("타겟 목록 캐시 무효화 (email: {})", email);
        } catch (Exception e) {
            log.warn("타겟 목록 캐시 무효화 실패 (email: {}): {}", email, e.getMessage());
        }
    }

    /**
     * 빈 문자열을 null로 정규화합니다.
     */
    private String normalizeId(String id) {
        if (id == null) return null;
        String trimmed = id.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
