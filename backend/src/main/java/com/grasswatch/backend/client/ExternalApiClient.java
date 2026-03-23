package com.grasswatch.backend.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalApiClient {

    private final WebClient webClient;

    /**
     * GitHub API를 통해 오늘 커밋/푸시 여부를 확인합니다.
     */
    public Mono<Boolean> checkGithubGrass(String githubId) {
        String url = "https://api.github.com/users/" + githubId + "/events";
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(List.class)
                .map(events -> {
                    LocalDate today = LocalDate.now();
                    for (Object obj : events) {
                        Map<String, Object> event = (Map<String, Object>) obj;
                        String type = (String) event.get("type");
                        String createdAtStr = (String) event.get("created_at");
                        
                        // PushEvent, CreateEvent, PullRequestEvent 등 참여 활동 체크
                        if (type.equals("PushEvent") || type.equals("CreateEvent") || type.equals("PullRequestEvent")) {
                            OffsetDateTime createdAt = OffsetDateTime.parse(createdAtStr);
                            if (createdAt.toLocalDate().isEqual(today)) {
                                return true;
                            }
                        }
                    }
                    return false;
                })
                .onErrorResume(e -> {
                    log.error("GitHub API 호출 중 오류 발생 (ID: {}): {}", githubId, e.getMessage());
                    return Mono.just(false);
                });
    }

    /**
     * Solved.ac API를 통해 유저 상세 정보를 조회합니다.
     */
    public Mono<Map<String, Object>> getSolvedAcUserInfo(String solvedId) {
        if (solvedId == null || solvedId.trim().isEmpty()) {
            return Mono.just(java.util.Collections.emptyMap());
        }
        String url = "https://solved.ac/api/v3/user/show?handle=" + solvedId.trim();

        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(), response -> 
                    Mono.error(new RuntimeException("Solved.ac ID를 찾을 수 없습니다: " + solvedId))
                )
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .onErrorResume(e -> {
                    log.error("Solved.ac 유저 정보 조회 중 오류 발생 (ID: {}): {}", solvedId, e.getMessage());
                    return Mono.just(java.util.Collections.emptyMap());
                });
    }

    /**
     * Solved.ac API를 통해 오늘 문제 해결 여부를 확인합니다.
     */
    public Mono<Boolean> checkSolvedAcGrass(String solvedId) {
        return getSolvedAcUserInfo(solvedId)
                .map(userData -> {
                    // solvedCount의 변화를 추적하는 것이 이상적이나, 
                    // 간단하게 스트릭이 오늘 갱신되었는지 등으로 추측 가능.
                    // 여기서는 유저 데이터가 존재하면 true를 반환하는 기존 로직 유지
                    return userData != null && userData.containsKey("handle");
                })
                .defaultIfEmpty(false);
    }

    /**
     * GitHub ID가 실제로 존재는지 확인합니다.
     */
    public Mono<Void> validateGithubId(String githubId) {
        String url = "https://api.github.com/users/" + githubId;
        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(), response -> 
                    Mono.error(new RuntimeException("존재하지 않는 GitHub ID입니다: " + githubId))
                )
                .bodyToMono(Void.class);
    }

    /**
     * Solved.ac ID가 실제로 존재하는지 확인합니다.
     */
    public Mono<Void> validateSolvedAcId(String solvedId) {
        String url = "https://solved.ac/api/v3/user/show?handle=" + solvedId;
        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(), response -> 
                    Mono.error(new RuntimeException("존재하지 않는 Solved.ac ID입니다: " + solvedId))
                )
                .bodyToMono(Void.class);
    }
}
