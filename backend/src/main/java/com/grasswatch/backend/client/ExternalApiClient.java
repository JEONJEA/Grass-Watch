package com.grasswatch.backend.client;

import com.grasswatch.backend.dto.SolvedGrassData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.ParameterizedTypeReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalApiClient {

    private final WebClient webClient;

    // === 캐싱 (Rate Limit 대비) ===
    private record CacheEntry<T>(T data, long expireAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > expireAt;
        }
    }

    private final ConcurrentHashMap<String, CacheEntry<List<SolvedGrassData>>> solvedGrassCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CacheEntry<Map<String, Object>>> solvedUserInfoCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 15 * 60 * 1000; // 15분

    /**
     * GitHub API를 통해 오늘 커밋/푸시 여부를 확인합니다.
     */
    public Mono<Boolean> checkGithubGrass(String githubId) {
        String url = "https://api.github.com/users/" + githubId + "/events";

        return webClient.get()
                .uri(url)
                .header("User-Agent", "GrassWatch-Backend")
                .retrieve()
                .bodyToMono(List.class)
                .map(events -> {
                    LocalDate today = LocalDate.now();
                    for (Object obj : events) {
                        Map<String, Object> event = (Map<String, Object>) obj;
                        String type = (String) event.get("type");
                        String createdAtStr = (String) event.get("created_at");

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
     * Solved.ac API를 통해 유저 상세 정보를 조회합니다. (캐싱 적용)
     */
    public Mono<Map<String, Object>> getSolvedAcUserInfo(String solvedId) {
        if (solvedId == null || solvedId.trim().isEmpty()) {
            return Mono.just(Collections.emptyMap());
        }

        String key = solvedId.trim().toLowerCase();
        CacheEntry<Map<String, Object>> cached = solvedUserInfoCache.get(key);
        if (cached != null && !cached.isExpired()) {
            log.debug("Solved.ac UserInfo 캐시 히트 (ID: {})", solvedId);
            return Mono.just(cached.data());
        }

        String url = "https://solved.ac/api/v3/user/show?handle=" + solvedId.trim();

        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(),
                        response -> Mono.error(new RuntimeException("Solved.ac ID를 찾을 수 없습니다: " + solvedId)))
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnNext(data -> solvedUserInfoCache.put(key,
                        new CacheEntry<>(data, System.currentTimeMillis() + CACHE_TTL_MS)))
                .onErrorResume(e -> {
                    log.error("Solved.ac 유저 정보 조회 중 오류 발생 (ID: {}): {}", solvedId, e.getMessage());
                    return Mono.just(Collections.emptyMap());
                });
    }

    /**
     * Solved.ac API를 통해 잔디(grass) 데이터를 가져옵니다. (캐싱 적용)
     * 날짜별 문제풀이 횟수를 반환합니다.
     */
    public Mono<List<SolvedGrassData>> fetchSolvedGrass(String solvedId) {
        if (solvedId == null || solvedId.trim().isEmpty()) {
            return Mono.just(Collections.emptyList());
        }

        String key = solvedId.trim().toLowerCase();
        CacheEntry<List<SolvedGrassData>> cached = solvedGrassCache.get(key);
        if (cached != null && !cached.isExpired()) {
            log.debug("Solved.ac Grass 캐시 히트 (ID: {})", solvedId);
            return Mono.just(cached.data());
        }

        String url = "https://solved.ac/api/v3/user/grass?handle=" + solvedId.trim() + "&topic=default";

        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(),
                        response -> Mono.error(new RuntimeException("Solved.ac 잔디 데이터를 가져올 수 없습니다: " + solvedId)))
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .map(responseMap -> {
                    List<SolvedGrassData> result = new ArrayList<>();
                    Object grassObj = responseMap.get("grass");
                    if (grassObj instanceof List<?> grassList) {
                        for (Object item : grassList) {
                            if (item instanceof Map<?, ?> map) {
                                String date = (String) map.get("date");
                                Object countObj = map.get("value");
                                int count = 0;
                                if (countObj instanceof Number num) {
                                    count = num.intValue();
                                }
                                if (date != null) {
                                    // date 형식이 "2026-01-01T00:00:00.000Z" 같은 경우 날짜만 추출
                                    if (date.contains("T")) {
                                        date = date.substring(0, 10);
                                    }
                                    result.add(new SolvedGrassData(date, count));
                                }
                            }
                        }
                    }
                    return result;
                })
                .doOnNext(data -> solvedGrassCache.put(key,
                        new CacheEntry<>(data, System.currentTimeMillis() + CACHE_TTL_MS)))
                .onErrorResume(e -> {
                    log.error("Solved.ac 잔디 데이터 조회 중 오류 발생 (ID: {}): {}", solvedId, e.getMessage());
                    return Mono.just(Collections.emptyList());
                });
    }

    /**
     * Solved.ac API를 통해 오늘 문제 해결 여부를 확인합니다.
     * 실제 grass 데이터에서 오늘 날짜의 count를 확인합니다.
     */
    public Mono<Boolean> checkSolvedAcGrass(String solvedId) {
        return fetchSolvedGrass(solvedId)
                .map(grassList -> {
                    String today = LocalDate.now().toString(); // "2026-03-25" 형식
                    return grassList.stream()
                            .anyMatch(g -> today.equals(g.date()) && g.count() > 0);
                })
                .defaultIfEmpty(false);
    }

    /**
     * GitHub ID가 실제로 존재하는지 확인합니다.
     */
    public Mono<Void> validateGithubId(String githubId) {
        String url = "https://api.github.com/users/" + githubId;
        return webClient.get()
                .uri(url)
                .header("User-Agent", "GrassWatch-Backend")
                .retrieve()
                .onStatus(status -> status.value() == 404,
                        response -> Mono.error(new RuntimeException("존재하지 않는 GitHub ID입니다: " + githubId)))
                .onStatus(status -> status.is4xxClientError(),
                        response -> Mono.empty()) // 403 Rate Limit 등은 검증 스킵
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
                .onStatus(status -> status.is4xxClientError(),
                        response -> Mono.error(new RuntimeException("존재하지 않는 Solved.ac ID입니다: " + solvedId)))
                .bodyToMono(Void.class);
    }
}
