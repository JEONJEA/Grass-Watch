package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.InquiryDto;
import com.grasswatch.backend.dto.InquiryMessageDto;
import com.grasswatch.backend.security.CurrentUserProvider;
import com.grasswatch.backend.service.InquiryService;
import com.grasswatch.backend.service.RateLimitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/inquiries")
@RequiredArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;
    private final RateLimitService rateLimitService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    public ResponseEntity<InquiryDto.UserResponse> create(@Valid @RequestBody InquiryDto.CreateRequest request) {
        rateLimitService.check(
                "inquiry",
                String.valueOf(currentUserProvider.getCurrentUserId()),
                5,
                Duration.ofMinutes(10));
        return ResponseEntity.status(HttpStatus.CREATED).body(inquiryService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<InquiryDto.UserResponse>> getMyInquiries() {
        return ResponseEntity.ok(inquiryService.getMyInquiries());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InquiryDto.UserResponse> getMyInquiry(@PathVariable Long id) {
        return ResponseEntity.ok(inquiryService.getMyInquiry(id));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<InquiryMessageDto.ConversationResponse> getMyMessages(
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(required = false) Long afterId,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(inquiryService.getMyMessages(id, beforeId, afterId, limit));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<InquiryMessageDto.Response> addUserMessage(
            @PathVariable Long id,
            @Valid @RequestBody InquiryMessageDto.CreateRequest request) {
        rateLimitService.check(
                "inquiry-message",
                String.valueOf(currentUserProvider.getCurrentUserId()),
                20,
                Duration.ofMinutes(10));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inquiryService.addUserMessage(id, request));
    }
}
