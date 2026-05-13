package com.grasswatch.backend.dto;

import com.grasswatch.backend.dto.SolvedGrassData;
import lombok.*;
import java.util.List;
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
        private Long groupId;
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
        private boolean planted; // 둘 중 하나라도 잔디를 심었으면 true (하위호환)
        private boolean githubPlanted; // GitHub 잔디 여부
        private boolean solvedPlanted; // Solved.ac 잔디 여부
        private Long groupId;
        private String groupName;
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
        private List<SolvedGrassData> solvedGrass; // solved.ac 날짜별 잔디 데이터
    }
}
