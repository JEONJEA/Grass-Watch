package com.grasswatch.backend.dto;

import lombok.*;
import java.util.Map;

public class MonitorTargetDto {

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Request {
        private String name;
        private String githubId;
        private String solvedId;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Response {
        private Long id;
        private String name;
        private String githubId;
        private String solvedId;
        private boolean planted; // 오늘 잔디를 심었는지 여부
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DetailResponse {
        private Long id;
        private String name;
        private String githubId;
        private String solvedId;
        private Map<String, Object> solvedAcInfo;
    }
}
