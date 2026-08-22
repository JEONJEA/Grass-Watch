package com.grasswatch.backend.dto;

import com.grasswatch.backend.domain.InquiryMessageRole;
import com.grasswatch.backend.domain.InquiryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

public class InquiryMessageDto {

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "메시지 내용은 필수입니다.")
        @Size(max = 5000, message = "메시지는 5000자를 초과할 수 없습니다.")
        private String content;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private InquiryMessageRole senderRole;
        private String content;
        private Instant createdAt;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class ConversationResponse {
        private InquiryStatus status;
        private List<Response> messages;
        private boolean hasOlderMessages;
    }
}
