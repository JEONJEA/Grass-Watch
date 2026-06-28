package com.grasswatch.backend.service;

import com.grasswatch.backend.client.ExternalApiClient;
import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.dto.SolvedGrassData;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.TargetGroupRepository;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorTargetService {

    private final MonitorTargetRepository monitorTargetRepository;
    private final TargetGroupRepository targetGroupRepository;
    private final UserRepository userRepository;
    private final ExternalApiClient externalApiClient;
    private final RedisTemplate<String, Object> redisTemplate;

    // === Redis 캐시 설정 ===
    private static final String USER_TARGETS_PREFIX = "user_targets:";
    private static final long USER_TARGETS_TTL_MINUTES = 30;

    @Transactional
    public void addTarget(MonitorTargetDto.Request request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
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

        // 그룹 매핑
        TargetGroup group = null;
        // TODO : groupId가 현재 로그인한 사용자의 그룹인지 확인하지 않음
        if (request.getGroupId() != null) {
            group = targetGroupRepository.findById(request.getGroupId())
                    .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));
        }

        MonitorTarget target = MonitorTarget.builder()
                .name(name)
                .githubId(githubId)
                .solvedId(solvedId)
                .owner(user)
                .group(group)
                .build();
        monitorTargetRepository.save(target);
        evictUserTargetsCache(email);
    }


    @Transactional(readOnly = true)
    public List<MonitorTargetDto.Response> getTargets() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));

        // Layer 2: DB 타겟 목록을 Redis에서 우선 조회 (Look-aside)
        List<MonitorTarget> targets = getTargetsFromCacheOrDb(email, user);

        List<MonitorTargetDto.Response> responses = new ArrayList<>();
        for (MonitorTarget target : targets) {
            boolean githubPlanted = (target.getGithubId() != null) ?
                    externalApiClient.checkGithubGrass(target.getGithubId()) : false;
            boolean solvedPlanted = (target.getSolvedId() != null) ?
                    externalApiClient.checkSolvedAcGrass(target.getSolvedId()) : false;

            MonitorTargetDto.Response.ResponseBuilder builder = MonitorTargetDto.Response.builder()
                    .id(target.getId())
                    .name(target.getName())
                    .githubId(target.getGithubId())
                    .solvedId(target.getSolvedId())
                    .githubPlanted(githubPlanted)
                    .solvedPlanted(solvedPlanted)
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
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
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
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        String name = request.getName() != null ? request.getName().trim() : "";
        String githubId = normalizeId(request.getGithubId());
        String solvedId = normalizeId(request.getSolvedId());

        // 최소 하나의 ID는 필수
        if (githubId == null && solvedId == null) {
            throw new IllegalArgumentException("GitHub ID 또는 Solved.ac ID 중 하나는 반드시 입력해야 합니다.");
        }

        
        MonitorTarget target = monitorTargetRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("대상을 찾을 수 없습니다."));
        
        if (!target.getOwner().getEmail().equals(email)) {
            throw new SecurityException("수정 권한이 없습니다.");
        }

        // 변경된 ID만 유효성 검증
        boolean githubChanged = githubId != null && !githubId.equals(target.getGithubId());
        boolean solvedChanged = solvedId != null && !solvedId.equals(target.getSolvedId());

        if (githubChanged) {
            externalApiClient.validateGithubId(githubId);
        }
        if (solvedChanged) {
            externalApiClient.validateSolvedAcId(solvedId);
        }

        // 그룹 매핑
        TargetGroup group = null;
        
        if (request.getGroupId() != null) {
            group = targetGroupRepository.findById(request.getGroupId())
                    .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));
        }

        target.setName(name);
        target.setGithubId(githubId);
        target.setSolvedId(solvedId);
        target.setGroup(group);
        monitorTargetRepository.save(target);
        evictUserTargetsCache(email);
    }

    @Transactional
    public void deleteTarget(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        MonitorTarget target = monitorTargetRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("대상을 찾을 수 없습니다."));
        if (!target.getOwner().getEmail().equals(email)) {
            throw new SecurityException("삭제 권한이 없습니다.");
        }
        monitorTargetRepository.delete(target);
        evictUserTargetsCache(email);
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
                    MonitorTarget.MonitorTargetBuilder builder = MonitorTarget.builder()
                            .id(item.get("id") instanceof Number ? ((Number) item.get("id")).longValue() : null)
                            .name((String) item.get("name"))
                            .githubId((String) item.get("githubId"))
                            .solvedId((String) item.get("solvedId"));

                    // 캐시에서 그룹 정보 복원
                    if (item.get("groupId") != null) {
                        TargetGroup cachedGroup = TargetGroup.builder()
                                .id(item.get("groupId") instanceof Number ? ((Number) item.get("groupId")).longValue() : null)
                                .name((String) item.get("groupName"))
                                .build();
                        builder.group(cachedGroup);
                    }

                    targets.add(builder.build());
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
                if (t.getGroup() != null) {
                    item.put("groupId", t.getGroup().getId());
                    item.put("groupName", t.getGroup().getName());
                }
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
