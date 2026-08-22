package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.InquiryDto;
import com.grasswatch.backend.dto.InquiryMessageDto;
import com.grasswatch.backend.service.InquiryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/inquiries")
@RequiredArgsConstructor
@PreAuthorize("@adminAuthorization.isAdmin(authentication)")
public class AdminInquiryController {

    private final InquiryService inquiryService;

    @GetMapping
    public ResponseEntity<List<InquiryDto.AdminResponse>> getAllInquiries() {
        return ResponseEntity.ok(inquiryService.getAllInquiries());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InquiryDto.AdminResponse> getInquiry(@PathVariable Long id) {
        return ResponseEntity.ok(inquiryService.getInquiry(id));
    }

    @PatchMapping("/{id}/answer")
    public ResponseEntity<InquiryDto.AdminResponse> answer(@PathVariable Long id,
                                                      @Valid @RequestBody InquiryDto.AnswerRequest request) {
        return ResponseEntity.ok(inquiryService.answer(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<InquiryDto.AdminResponse> updateStatus(@PathVariable Long id,
                                                            @Valid @RequestBody InquiryDto.StatusRequest request) {
        return ResponseEntity.ok(inquiryService.updateStatus(id, request));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<InquiryMessageDto.ConversationResponse> getMessages(
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(required = false) Long afterId,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(inquiryService.getAdminMessages(id, beforeId, afterId, limit));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<InquiryMessageDto.Response> addAdminMessage(
            @PathVariable Long id,
            @Valid @RequestBody InquiryMessageDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inquiryService.addAdminMessage(id, request));
    }
}
