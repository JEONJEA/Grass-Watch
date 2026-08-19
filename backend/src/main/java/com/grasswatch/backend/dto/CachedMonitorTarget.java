package com.grasswatch.backend.dto;

public record CachedMonitorTarget(
        Long id,
        String name,
        String githubId,
        String solvedId,
        Long groupId,
        String groupName
) {
}
