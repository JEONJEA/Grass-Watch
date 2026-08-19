package com.grasswatch.backend.client;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.grasswatch.backend.dto.ActivityStatus;
import com.grasswatch.backend.dto.SolvedGrassData;
import com.grasswatch.backend.exception.ExternalServiceException;
import com.grasswatch.backend.exception.InvalidExternalIdentifierException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class ExternalApiClient {

    private static final String GITHUB_ACTIVITY_PREFIX = "github_activity:";
    private static final String SOLVED_INFO_PREFIX = "solved_info:";
    private static final String SOLVED_GRASS_PREFIX = "solved_grass:";
    private static final long GITHUB_CACHE_TTL_MINUTES = 10;
    private static final long SOLVED_CACHE_TTL_MINUTES = 15;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);
    private static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");
    private static final Set<String> CONTRIBUTION_EVENT_TYPES = Set.of(
            "PushEvent",
            "CreateEvent",
            "PullRequestEvent",
            "PullRequestReviewEvent",
            "IssuesEvent"
    );

    private final WebClient webClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final String githubToken;

    public ExternalApiClient(WebClient webClient,
                             StringRedisTemplate redisTemplate,
                             ObjectMapper objectMapper,
                             @Value("${external.github.token:}") String githubToken) {
        this.webClient = webClient;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.githubToken = githubToken == null ? "" : githubToken.trim();
    }

    public ActivityStatus getGithubActivityStatus(String githubId) {
        String normalizedId = normalize(githubId);
        String key = GITHUB_ACTIVITY_PREFIX + normalizedId;
        Optional<ActivityStatus> cached = getCachedStatus(key);
        if (cached.isPresent()) {
            return cached.get();
        }

        ActivityStatus status = callGithubActivityApi(normalizedId);
        cacheStatus(key, status, GITHUB_CACHE_TTL_MINUTES);
        return status;
    }

    public ActivityStatus getSolvedActivityStatus(String solvedId) {
        String today = LocalDate.now(SERVICE_ZONE).toString();
        return fetchSolvedGrass(solvedId).stream()
                .anyMatch(grass -> today.equals(grass.date()) && grass.count() > 0)
                ? ActivityStatus.ACTIVE
                : ActivityStatus.INACTIVE;
    }

    public Map<String, Object> getSolvedAcUserInfo(String solvedId) {
        String normalizedId = normalize(solvedId);
        String key = SOLVED_INFO_PREFIX + normalizedId;
        Optional<Map<String, Object>> cached = readJsonCache(
                key, new TypeReference<Map<String, Object>>() { });
        if (cached.isPresent()) {
            return cached.get();
        }

        Map<String, Object> result = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("solved.ac")
                        .path("/api/v3/user/show")
                        .queryParam("handle", normalizedId)
                        .build())
                .retrieve()
                .onStatus(status -> status.value() == 400 || status.value() == 404,
                        response -> Mono.error(new InvalidExternalIdentifierException(
                                "존재하지 않는 Solved.ac ID입니다: " + solvedId)))
                .onStatus(HttpStatusCode::isError,
                        response -> Mono.error(new ExternalServiceException(
                                "Solved.ac 사용자 정보를 가져오지 못했습니다.")))
                .bodyToMono(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() { })
                .timeout(REQUEST_TIMEOUT)
                .onErrorMap(this::mapSolvedException)
                .blockOptional()
                .orElse(Collections.emptyMap());

        if (!result.isEmpty()) {
            writeJsonCache(key, result, SOLVED_CACHE_TTL_MINUTES);
        }
        return result;
    }

    public List<SolvedGrassData> fetchSolvedGrass(String solvedId) {
        String normalizedId = normalize(solvedId);
        String key = SOLVED_GRASS_PREFIX + normalizedId;
        Optional<List<SolvedGrassData>> cached = readJsonCache(
                key, new TypeReference<List<SolvedGrassData>>() { });
        if (cached.isPresent()) {
            return cached.get();
        }

        Map<String, Object> response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("solved.ac")
                        .path("/api/v3/user/grass")
                        .queryParam("handle", normalizedId)
                        .queryParam("topic", "default")
                        .build())
                .retrieve()
                .onStatus(status -> status.value() == 400 || status.value() == 404,
                        ignored -> Mono.error(new InvalidExternalIdentifierException(
                                "존재하지 않는 Solved.ac ID입니다: " + solvedId)))
                .onStatus(HttpStatusCode::isError,
                        ignored -> Mono.error(new ExternalServiceException(
                                "Solved.ac 잔디 데이터를 가져오지 못했습니다.")))
                .bodyToMono(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() { })
                .timeout(REQUEST_TIMEOUT)
                .onErrorMap(this::mapSolvedException)
                .blockOptional()
                .orElse(Collections.emptyMap());

        List<SolvedGrassData> result = parseSolvedGrass(response.get("grass"));
        if (!result.isEmpty()) {
            writeJsonCache(key, result, SOLVED_CACHE_TTL_MINUTES);
        }
        return result;
    }

    public void validateGithubId(String githubId) {
        String normalizedId = normalize(githubId);
        githubRequest("/users/{id}", normalizedId)
                .retrieve()
                .onStatus(status -> status.value() == 400 || status.value() == 404,
                        ignored -> Mono.error(new InvalidExternalIdentifierException(
                                "존재하지 않는 GitHub ID입니다: " + githubId)))
                .onStatus(HttpStatusCode::isError,
                        ignored -> Mono.error(new ExternalServiceException(
                                "GitHub ID를 검증하지 못했습니다.")))
                .bodyToMono(Void.class)
                .timeout(REQUEST_TIMEOUT)
                .onErrorMap(this::mapGithubException)
                .block();
    }

    public void validateSolvedAcId(String solvedId) {
        String normalizedId = normalize(solvedId);
        webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("solved.ac")
                        .path("/api/v3/user/show")
                        .queryParam("handle", normalizedId)
                        .build())
                .retrieve()
                .onStatus(status -> status.value() == 400 || status.value() == 404,
                        ignored -> Mono.error(new InvalidExternalIdentifierException(
                                "존재하지 않는 Solved.ac ID입니다: " + solvedId)))
                .onStatus(HttpStatusCode::isError,
                        ignored -> Mono.error(new ExternalServiceException(
                                "Solved.ac ID를 검증하지 못했습니다.")))
                .bodyToMono(Void.class)
                .timeout(REQUEST_TIMEOUT)
                .onErrorMap(this::mapSolvedException)
                .block();
    }

    private ActivityStatus callGithubActivityApi(String githubId) {
        List<GithubEvent> events = githubRequest("/users/{id}/events/public", githubId)
                .retrieve()
                .onStatus(status -> status.value() == 404,
                        ignored -> Mono.error(new InvalidExternalIdentifierException(
                                "존재하지 않는 GitHub ID입니다: " + githubId)))
                .onStatus(HttpStatusCode::isError,
                        ignored -> Mono.error(new ExternalServiceException(
                                "GitHub 활동 정보를 가져오지 못했습니다.")))
                .bodyToFlux(GithubEvent.class)
                .collectList()
                .timeout(REQUEST_TIMEOUT)
                .onErrorMap(this::mapGithubException)
                .blockOptional()
                .orElse(Collections.emptyList());

        LocalDate today = LocalDate.now(SERVICE_ZONE);
        return events.stream()
                .filter(event -> CONTRIBUTION_EVENT_TYPES.contains(event.type()))
                .map(GithubEvent::createdAt)
                .filter(java.util.Objects::nonNull)
                .map(timestamp -> timestamp.atZoneSameInstant(SERVICE_ZONE).toLocalDate())
                .anyMatch(today::equals)
                ? ActivityStatus.ACTIVE
                : ActivityStatus.INACTIVE;
    }

    private WebClient.RequestHeadersSpec<?> githubRequest(String pathTemplate, String githubId) {
        WebClient.RequestHeadersSpec<?> request = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("api.github.com")
                        .path(pathTemplate)
                        .queryParamIfPresent("per_page",
                                pathTemplate.contains("events") ? Optional.of(100) : Optional.empty())
                        .build(githubId))
                .header(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .header(HttpHeaders.USER_AGENT, "GrassWatch-Backend")
                .header("X-GitHub-Api-Version", "2022-11-28");
        if (!githubToken.isEmpty()) {
            request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + githubToken);
        }
        return request;
    }

    private List<SolvedGrassData> parseSolvedGrass(Object grassObject) {
        if (!(grassObject instanceof List<?> grassList)) {
            return Collections.emptyList();
        }
        List<SolvedGrassData> result = new ArrayList<>();
        for (Object item : grassList) {
            if (!(item instanceof Map<?, ?> map)) {
                continue;
            }
            Object dateValue = map.get("date");
            if (!(dateValue instanceof String date)) {
                continue;
            }
            if (date.contains("T") && date.length() >= 10) {
                date = date.substring(0, 10);
            }
            Object countValue = map.get("value");
            int count = countValue instanceof Number number ? number.intValue() : 0;
            result.add(new SolvedGrassData(date, count));
        }
        return result;
    }

    private Optional<ActivityStatus> getCachedStatus(String key) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            return cached == null ? Optional.empty() : Optional.of(ActivityStatus.valueOf(cached));
        } catch (RuntimeException exception) {
            log.warn("외부 활동 상태 캐시 조회 실패 (key: {}): {}", key, exception.getMessage());
            return Optional.empty();
        }
    }

    private void cacheStatus(String key, ActivityStatus status, long ttlMinutes) {
        try {
            redisTemplate.opsForValue().set(key, status.name(), ttlMinutes, TimeUnit.MINUTES);
        } catch (RuntimeException exception) {
            log.warn("외부 활동 상태 캐시 저장 실패 (key: {}): {}", key, exception.getMessage());
        }
    }

    private <T> Optional<T> readJsonCache(String key, TypeReference<T> type) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            return cached == null ? Optional.empty() : Optional.of(objectMapper.readValue(cached, type));
        } catch (Exception exception) {
            log.warn("외부 API JSON 캐시 조회 실패 (key: {}): {}", key, exception.getMessage());
            return Optional.empty();
        }
    }

    private void writeJsonCache(String key, Object value, long ttlMinutes) {
        try {
            redisTemplate.opsForValue().set(
                    key, objectMapper.writeValueAsString(value), ttlMinutes, TimeUnit.MINUTES);
        } catch (Exception exception) {
            log.warn("외부 API JSON 캐시 저장 실패 (key: {}): {}", key, exception.getMessage());
        }
    }

    private RuntimeException mapGithubException(Throwable exception) {
        if (exception instanceof InvalidExternalIdentifierException invalid) {
            return invalid;
        }
        if (exception instanceof ExternalServiceException external) {
            return external;
        }
        if (exception instanceof WebClientResponseException.NotFound) {
            return new InvalidExternalIdentifierException("존재하지 않는 GitHub ID입니다.");
        }
        return new ExternalServiceException("GitHub API 연결에 실패했습니다.", exception);
    }

    private RuntimeException mapSolvedException(Throwable exception) {
        if (exception instanceof InvalidExternalIdentifierException invalid) {
            return invalid;
        }
        if (exception instanceof ExternalServiceException external) {
            return external;
        }
        if (exception instanceof WebClientResponseException.NotFound) {
            return new InvalidExternalIdentifierException("존재하지 않는 Solved.ac ID입니다.");
        }
        return new ExternalServiceException("Solved.ac API 연결에 실패했습니다.", exception);
    }

    private String normalize(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("외부 서비스 ID는 비어있을 수 없습니다.");
        }
        return identifier.trim().toLowerCase(Locale.ROOT);
    }

    private record GithubEvent(String type,
                               @com.fasterxml.jackson.annotation.JsonProperty("created_at")
                               OffsetDateTime createdAt) {
    }
}
