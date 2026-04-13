package com.grasswatch.backend.client;

import com.grasswatch.backend.dto.SolvedGrassData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

import org.springframework.core.ParameterizedTypeReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalApiClient {

    private final WebClient webClient;
    private final RedisTemplate<String, Object> redisTemplate;

    // === Redis 캐시 키 접두사 및 TTL ===
    private static final String GITHUB_GRASS_PREFIX = "github_grass:";
    private static final String SOLVED_INFO_PREFIX = "solved_info:";
    private static final String SOLVED_GRASS_PREFIX = "solved_grass:";

    private static final long GITHUB_CACHE_TTL_MINUTES = 10;
    private static final long SOLVED_CACHE_TTL_MINUTES = 15;

    /**
     * GitHub API를 통해 오늘 커밋/푸시 여부를 확인합니다. (Redis 캐싱 적용)
     */
    public Mono<Boolean> checkGithubGrass(String githubId) {
        String key = GITHUB_GRASS_PREFIX + githubId.trim().toLowerCase();

        return Mono.fromCallable(() -> redisTemplate.opsForValue().get(key))
                .flatMap(cached -> {
                    log.debug("GitHub Grass 캐시 히트 (ID: {})", githubId);
                    return Mono.just((Boolean) cached);
                })
                .switchIfEmpty(
                        callGithubGrassApi(githubId)
                                .doOnNext(result -> {
                                    try {
                                        redisTemplate.opsForValue().set(key, result,
                                                GITHUB_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                                        log.debug("GitHub Grass 캐시 저장 (ID: {}, result: {})", githubId, result);
                                    } catch (Exception e) {
                                        log.warn("GitHub Grass Redis 캐시 저장 실패 (ID: {}): {}", githubId, e.getMessage());
                                    }
                                })
                );
    }

    /**
     * GitHub API 실제 호출 (내부 메서드)
     */
    private Mono<Boolean> callGithubGrassApi(String githubId) {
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
     * Solved.ac API를 통해 유저 상세 정보를 조회합니다. (Redis 캐싱 적용)
     */
    @SuppressWarnings("unchecked")
    public Mono<Map<String, Object>> getSolvedAcUserInfo(String solvedId) {
        if (solvedId == null || solvedId.trim().isEmpty()) {
            return Mono.just(Collections.emptyMap());
        }

        String key = SOLVED_INFO_PREFIX + solvedId.trim().toLowerCase();

        return Mono.fromCallable(() -> redisTemplate.opsForValue().get(key))
                .flatMap(cached -> {
                    log.debug("Solved.ac UserInfo 캐시 히트 (ID: {})", solvedId);
                    return Mono.just((Map<String, Object>) cached);
                })
                .switchIfEmpty(
                        callSolvedAcUserInfoApi(solvedId)
                                .doOnNext(data -> {
                                    try {
                                        if (!data.isEmpty()) {
                                            redisTemplate.opsForValue().set(key, data,
                                                    SOLVED_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                                            log.debug("Solved.ac UserInfo 캐시 저장 (ID: {})", solvedId);
                                        }
                                    } catch (Exception e) {
                                        log.warn("Solved.ac UserInfo Redis 캐시 저장 실패 (ID: {}): {}", solvedId, e.getMessage());
                                    }
                                })
                );
    }

    /**
     * Solved.ac 유저 정보 API 실제 호출 (내부 메서드)
     */
    private Mono<Map<String, Object>> callSolvedAcUserInfoApi(String solvedId) {
        String url = "https://solved.ac/api/v3/user/show?handle=" + solvedId.trim();

        return webClient.get()
                .uri(url)
                .retrieve()
                .onStatus(status -> status.is4xxClientError(),
                        response -> Mono.error(new RuntimeException("Solved.ac ID를 찾을 수 없습니다: " + solvedId)))
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .onErrorResume(e -> {
                    log.error("Solved.ac 유저 정보 조회 중 오류 발생 (ID: {}): {}", solvedId, e.getMessage());
                    return Mono.just(Collections.emptyMap());
                });
    }

    /**
     * Solved.ac API를 통해 잔디(grass) 데이터를 가져옵니다. (Redis 캐싱 적용)
     * 날짜별 문제풀이 횟수를 반환합니다.
     */
    @SuppressWarnings("unchecked")
    public Mono<List<SolvedGrassData>> fetchSolvedGrass(String solvedId) {
        if (solvedId == null || solvedId.trim().isEmpty()) {
            return Mono.just(Collections.emptyList());
        }

        String key = SOLVED_GRASS_PREFIX + solvedId.trim().toLowerCase();

        return Mono.fromCallable(() -> redisTemplate.opsForValue().get(key))
                .flatMap(cached -> {
                    log.debug("Solved.ac Grass 캐시 히트 (ID: {})", solvedId);
                    // Redis에서 가져온 데이터를 SolvedGrassData 리스트로 변환
                    List<Map<String, Object>> rawList = (List<Map<String, Object>>) cached;
                    List<SolvedGrassData> result = new ArrayList<>();
                    for (Map<String, Object> item : rawList) {
                        String date = (String) item.get("date");
                        int count = item.get("count") instanceof Number
                                ? ((Number) item.get("count")).intValue() : 0;
                        result.add(new SolvedGrassData(date, count));
                    }
                    return Mono.just(result);
                })
                .switchIfEmpty(
                        callSolvedGrassApi(solvedId)
                                .doOnNext(data -> {
                                    try {
                                        if (!data.isEmpty()) {
                                            redisTemplate.opsForValue().set(key, data,
                                                    SOLVED_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                                            log.debug("Solved.ac Grass 캐시 저장 (ID: {})", solvedId);
                                        }
                                    } catch (Exception e) {
                                        log.warn("Solved.ac Grass Redis 캐시 저장 실패 (ID: {}): {}", solvedId, e.getMessage());
                                    }
                                })
                );
    }

    /**
     * Solved.ac 잔디 API 실제 호출 (내부 메서드)
     */
    private Mono<List<SolvedGrassData>> callSolvedGrassApi(String solvedId) {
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
