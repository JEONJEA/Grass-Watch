package com.grasswatch.backend.service;

import com.grasswatch.backend.client.ExternalApiClient;
import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.dto.ActivityStatus;
import com.grasswatch.backend.dto.CachedMonitorTarget;
import com.grasswatch.backend.dto.SolvedGrassData;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.TargetGroupRepository;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorTargetService {

    private final MonitorTargetRepository monitorTargetRepository;
    private final TargetGroupRepository targetGroupRepository;
    private final UserRepository userRepository;
    private final ExternalApiClient externalApiClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final CacheInvalidationService cacheInvalidationService;

    // === Redis 캐시 설정 ===
    private static final String USER_TARGETS_PREFIX = "user_targets:";
    private static final long USER_TARGETS_TTL_MINUTES = 30;

    @Transactional
    public void addTarget(MonitorTargetDto.Request request) {
        String email = getCurrentEmail();
        String name = request.getName() != null ? request.getName().trim() : "";
        String githubId = normalizeId(request.getGithubId());
        String solvedId = normalizeId(request.getSolvedId());

        // 최소 하나의 ID는 필수
        if (githubId == null && solvedId == null) {
            throw new IllegalArgumentException("GitHub ID 또는 Solved.ac ID 중 하나는 반드시 입력해야 합니다.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));

        // ID 유효성 검증
        if (githubId != null) {
            externalApiClient.validateGithubId(githubId);
        }
        if (solvedId != null) {
            externalApiClient.validateSolvedAcId(solvedId);
        }

        TargetGroup group = findOwnedGroup(request.getGroupId(), user);

        MonitorTarget target = MonitorTarget.builder()
                .name(name)
                .githubId(githubId)
                .solvedId(solvedId)
                .owner(user)
                .group(group)
                .build();
        monitorTargetRepository.save(target);
        cacheInvalidationService.evictUserTargetsAfterCommit(user.getId());
    }

    @Transactional(readOnly = true)
    public List<MonitorTargetDto.Response> getTargets() {
        String email = getCurrentEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));

        // Layer 2: DB 타겟 목록을 Redis에서 우선 조회 (Look-aside)
        List<MonitorTarget> targets = getTargetsFromCacheOrDb(user);

        List<MonitorTargetDto.Response> responses = new ArrayList<>();
        for (MonitorTarget target : targets) {
            ActivityStatus githubStatus = target.getGithubId() == null
                    ? ActivityStatus.INACTIVE
                    : safeActivityStatus(() -> externalApiClient.getGithubActivityStatus(target.getGithubId()));
            ActivityStatus solvedStatus = target.getSolvedId() == null
                    ? ActivityStatus.INACTIVE
                    : safeActivityStatus(() -> externalApiClient.getSolvedActivityStatus(target.getSolvedId()));
            boolean githubPlanted = githubStatus == ActivityStatus.ACTIVE;
            boolean solvedPlanted = solvedStatus == ActivityStatus.ACTIVE;

            MonitorTargetDto.Response.ResponseBuilder builder = MonitorTargetDto.Response.builder()
                    .id(target.getId())
                    .name(target.getName())
                    .githubId(target.getGithubId())
                    .solvedId(target.getSolvedId())
                    .githubPlanted(githubPlanted)
                    .solvedPlanted(solvedPlanted)
                    .githubStatus(githubStatus)
                    .solvedStatus(solvedStatus)
                    .planted(githubPlanted || solvedPlanted);

            if (target.getGroup() != null) {
                builder.groupId(target.getGroup().getId())
                       .groupName(target.getGroup().getName());
            }

            responses.add(builder.build());
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public MonitorTargetDto.DetailResponse getTargetDetail(String idOrHandle) {
        String email = getCurrentEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));

        MonitorTarget target = null;
        try {
            Long numericId = Long.parseLong(idOrHandle);
            target = monitorTargetRepository.findByIdAndOwner(numericId, user).orElse(null);
        } catch (NumberFormatException ignored) {
        }

        if (target == null) {
            target = monitorTargetRepository.findByOwnerAndGithubId(user, idOrHandle)
                    .orElseThrow(() -> new NoSuchElementException("대상을 찾을 수 없습니다: " + idOrHandle));
        }

        Map<String, Object> solvedAcInfo = Collections.emptyMap();
        List<SolvedGrassData> solvedGrass = Collections.emptyList();

        if (target.getSolvedId() != null && !target.getSolvedId().isEmpty()) {
            solvedAcInfo = externalApiClient.getSolvedAcUserInfo(target.getSolvedId());
            solvedGrass = externalApiClient.fetchSolvedGrass(target.getSolvedId());
        }

        return MonitorTargetDto.DetailResponse.builder()
                .id(target.getId())
                .name(target.getName())
                .githubId(target.getGithubId())
                .solvedId(target.getSolvedId())
                .solvedAcInfo(solvedAcInfo)
                .solvedGrass(solvedGrass)
                .build();
    }

    @Transactional
    public void updateTarget(Long id, MonitorTargetDto.Request request) {
        String email = getCurrentEmail();
        String name = request.getName() != null ? request.getName().trim() : "";
        String githubId = normalizeId(request.getGithubId());
        String solvedId = normalizeId(request.getSolvedId());

        // 최소 하나의 ID는 필수
        if (githubId == null && solvedId == null) {
            throw new IllegalArgumentException("GitHub ID 또는 Solved.ac ID 중 하나는 반드시 입력해야 합니다.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));

        MonitorTarget target = monitorTargetRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("대상을 찾을 수 없습니다."));

        // 변경된 ID만 유효성 검증
        boolean githubChanged = githubId != null && !githubId.equals(target.getGithubId());
        boolean solvedChanged = solvedId != null && !solvedId.equals(target.getSolvedId());

        if (githubChanged) {
            externalApiClient.validateGithubId(githubId);
        }
        if (solvedChanged) {
            externalApiClient.validateSolvedAcId(solvedId);
        }

        TargetGroup group = findOwnedGroup(request.getGroupId(), user);

        target.setName(name);
        target.setGithubId(githubId);
        target.setSolvedId(solvedId);
        target.setGroup(group);
        monitorTargetRepository.save(target);
        cacheInvalidationService.evictUserTargetsAfterCommit(user.getId());
    }

    @Transactional
    public void deleteTarget(Long id) {
        String email = getCurrentEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));
        MonitorTarget target = monitorTargetRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("대상을 찾을 수 없습니다."));
        monitorTargetRepository.delete(target);
        cacheInvalidationService.evictUserTargetsAfterCommit(user.getId());
    }

    // ========== Redis 캐시 헬퍼 메서드 ==========

    private String getCurrentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    /**
     * Redis에서 타겟 목록을 조회하고, 없으면 DB에서 가져와 캐싱합니다. (Look-aside)
     * MonitorTarget 엔티티의 @ManyToOne(LAZY) 직렬화 문제를 방지하기 위해
     * 간소화된 Map 형태로 저장합니다.
     */
    private List<MonitorTarget> getTargetsFromCacheOrDb(User user) {
        String key = USER_TARGETS_PREFIX + user.getId();

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                log.debug("타겟 목록 캐시 히트 (userId: {})", user.getId());
                List<CachedMonitorTarget> rawList = objectMapper.readValue(
                        cached, new TypeReference<List<CachedMonitorTarget>>() { });
                List<MonitorTarget> targets = new ArrayList<>();
                for (CachedMonitorTarget item : rawList) {
                    MonitorTarget.MonitorTargetBuilder builder = MonitorTarget.builder()
                            .id(item.id())
                            .name(item.name())
                            .githubId(item.githubId())
                            .solvedId(item.solvedId());

                    // 캐시에서 그룹 정보 복원
                    if (item.groupId() != null) {
                        TargetGroup cachedGroup = TargetGroup.builder()
                                .id(item.groupId())
                                .name(item.groupName())
                                .build();
                        builder.group(cachedGroup);
                    }

                    targets.add(builder.build());
                }
                return targets;
            }
        } catch (Exception e) {
            log.warn("타겟 목록 Redis 캐시 조회 실패 (userId: {}): {}", user.getId(), e.getMessage());
        }

        // Cache Miss: DB에서 조회
        log.debug("타겟 목록 캐시 미스 → DB 조회 (userId: {})", user.getId());
        List<MonitorTarget> targets = monitorTargetRepository.findAllByOwnerOrderByIdAsc(user);

        // 엔티티를 간소화된 Map으로 변환하여 Redis에 저장 (LAZY 직렬화 문제 방지)
        try {
            List<CachedMonitorTarget> cacheData = new ArrayList<>();
            for (MonitorTarget t : targets) {
                cacheData.add(new CachedMonitorTarget(
                        t.getId(),
                        t.getName(),
                        t.getGithubId(),
                        t.getSolvedId(),
                        t.getGroup() == null ? null : t.getGroup().getId(),
                        t.getGroup() == null ? null : t.getGroup().getName()
                ));
            }
            redisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(cacheData),
                    USER_TARGETS_TTL_MINUTES,
                    TimeUnit.MINUTES);
            log.debug("타겟 목록 캐시 저장 (userId: {}, count: {})", user.getId(), targets.size());
        } catch (Exception e) {
            log.warn("타겟 목록 Redis 캐시 저장 실패 (userId: {}): {}", user.getId(), e.getMessage());
        }

        return targets;
    }

    /**
     * 빈 문자열을 null로 정규화합니다.
     */
    private String normalizeId(String id) {
        if (id == null) return null;
        String trimmed = id.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private TargetGroup findOwnedGroup(Long groupId, User owner) {
        if (groupId == null) {
            return null;
        }
        return targetGroupRepository.findByIdAndOwner(groupId, owner)
                .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));
    }

    private ActivityStatus safeActivityStatus(Supplier<ActivityStatus> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException exception) {
            log.warn("외부 활동 상태 조회 실패: {}", exception.getMessage());
            return ActivityStatus.UNKNOWN;
        }
    }
}
