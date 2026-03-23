package com.grasswatch.backend.service;

import com.grasswatch.backend.client.ExternalApiClient;
import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.MonitorTargetDto;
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
        String githubId = request.getGithubId() != null ? request.getGithubId().trim() : null;
        String solvedId = request.getSolvedId() != null ? request.getSolvedId().trim() : null;

        return Mono.justOrEmpty(userRepository.findByEmail(email))
                .switchIfEmpty(Mono.error(new RuntimeException("사용자를 찾을 수 없습니다.")))
                .flatMap(user -> {
                    Mono<Void> githubValidation = (githubId != null && !githubId.isEmpty()) ?
                            externalApiClient.validateGithubId(githubId) : Mono.empty();

                    Mono<Void> solvedValidation = (solvedId != null && !solvedId.isEmpty()) ?
                            externalApiClient.validateSolvedAcId(solvedId) : Mono.empty();

                    return Mono.when(githubValidation, solvedValidation)
                            .then(Mono.fromCallable(() -> {
                                MonitorTarget target = MonitorTarget.builder()
                                        .name(name)
                                        .githubId(githubId)
                                        .solvedId(solvedId)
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

        List<MonitorTarget> targets = monitorTargetRepository.findAllByOwner(user);

        return Flux.fromIterable(targets)
                .flatMap(target -> {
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
                                    .planted(tuple.getT1() || tuple.getT2()) // 둘 중 하나라도 심었으면 true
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
            // idOrHandle is not a long, treat as githubId
        }

        if (target == null) {
            target = monitorTargetRepository.findByOwnerAndGithubId(user, idOrHandle)
                    .orElseThrow(() -> new RuntimeException("대상을 찾을 수 없습니다: " + idOrHandle));
        }

        final MonitorTarget finalTarget = target;

        Mono<Map<String, Object>> solvedAcInfoMono = (finalTarget.getSolvedId() != null && !finalTarget.getSolvedId().isEmpty()) ?
                externalApiClient.getSolvedAcUserInfo(finalTarget.getSolvedId())
                        .defaultIfEmpty(Collections.emptyMap()) : Mono.just(Collections.emptyMap());

        return solvedAcInfoMono.map(solvedAcInfo -> MonitorTargetDto.DetailResponse.builder()
                .id(finalTarget.getId())
                .name(finalTarget.getName())
                .githubId(finalTarget.getGithubId())
                .solvedId(finalTarget.getSolvedId())
                .solvedAcInfo(solvedAcInfo)
                .build());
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
}
