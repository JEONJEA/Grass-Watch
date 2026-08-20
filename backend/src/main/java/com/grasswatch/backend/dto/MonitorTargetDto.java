package com.grasswatch.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
        @NotBlank(message = "이름은 필수입니다.")
        @Size(max = 100, message = "이름은 100자를 초과할 수 없습니다.")
        private String name;

        @Size(max = 39, message = "GitHub ID는 39자를 초과할 수 없습니다.")
        @Pattern(regexp = "^$|^(?!-)[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?$", message = "GitHub ID 형식이 올바르지 않습니다.")
        private String githubId;

        @Size(max = 50, message = "Solved.ac ID는 50자를 초과할 수 없습니다.")
        @Pattern(regexp = "^$|^[A-Za-z0-9_]+$", message = "Solved.ac ID 형식이 올바르지 않습니다.")
        private String solvedId;

        @Positive(message = "그룹 ID는 양수여야 합니다.")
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
        private ActivityStatus githubStatus;
        private ActivityStatus solvedStatus;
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
