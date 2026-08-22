package com.grasswatch.backend.dto;

import com.grasswatch.backend.domain.InquiryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;

public class InquiryDto {

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "문의 제목은 필수입니다.")
        @Size(max = 100, message = "문의 제목은 100자를 초과할 수 없습니다.")
        private String title;

        @NotBlank(message = "문의 내용은 필수입니다.")
        @Size(max = 5000, message = "문의 내용은 5000자를 초과할 수 없습니다.")
        private String content;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class AnswerRequest {
        @NotBlank(message = "답변 내용은 필수입니다.")
        @Size(max = 5000, message = "답변 내용은 5000자를 초과할 수 없습니다.")
        private String answer;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class StatusRequest {
        @NotNull(message = "문의 상태는 필수입니다.")
        private InquiryStatus status;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class UserResponse {
        private Long id;
        private String title;
        private String content;
        private InquiryStatus status;
        private String adminAnswer;
        private Instant createdAt;
        private Instant updatedAt;
        private Instant answeredAt;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class AdminResponse {
        private Long id;
        private Long userId;
        private String userEmail;
        private String title;
        private String content;
        private InquiryStatus status;
        private String adminAnswer;
        private String answeredByEmail;
        private Instant createdAt;
        private Instant updatedAt;
        private Instant answeredAt;
    }
}
