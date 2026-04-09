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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorTargetService {

    private final MonitorTargetRepository monitorTargetRepository;
    private final UserRepository userRepository;
    private final ExternalApiClient externalApiClient;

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
                            .then();
                });
    }

    @Transactional(readOnly = true)
    public Mono<List<MonitorTargetDto.Response>> getTargets() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("사용자를 찾을 수 없습니다."));

        List<MonitorTarget> targets = monitorTargetRepository.findAllByOwnerOrderByIdAsc(user);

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
                    return Mono.empty();
                }).then();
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
