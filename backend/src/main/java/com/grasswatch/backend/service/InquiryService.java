package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.Inquiry;
import com.grasswatch.backend.domain.InquiryMessage;
import com.grasswatch.backend.domain.InquiryMessageRole;
import com.grasswatch.backend.domain.InquiryStatus;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.InquiryDto;
import com.grasswatch.backend.dto.InquiryMessageDto;
import com.grasswatch.backend.repository.InquiryRepository;
import com.grasswatch.backend.repository.InquiryMessageRepository;
import com.grasswatch.backend.repository.UserRepository;
import com.grasswatch.backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class InquiryService {

    private static final int DEFAULT_MESSAGE_PAGE_SIZE = 50;
    private static final int MAX_MESSAGE_PAGE_SIZE = 100;

    private final InquiryRepository inquiryRepository;
    private final InquiryMessageRepository inquiryMessageRepository;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional
    public InquiryDto.UserResponse create(InquiryDto.CreateRequest request) {
        User user = findCurrentUser();
        Inquiry inquiry = Inquiry.builder()
                .user(user)
                .title(normalizeRequired(request.getTitle(), "문의 제목은 비어있을 수 없습니다."))
                .content(normalizeRequired(request.getContent(), "문의 내용은 비어있을 수 없습니다."))
                .status(InquiryStatus.RECEIVED)
                .build();
        Inquiry savedInquiry = inquiryRepository.save(inquiry);
        inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(savedInquiry)
                .sender(user)
                .senderRole(InquiryMessageRole.USER)
                .content(savedInquiry.getContent())
                .build());
        return toUserResponse(savedInquiry);
    }

    @Transactional(readOnly = true)
    public List<InquiryDto.UserResponse> getMyInquiries() {
        User user = findCurrentUser();
        return inquiryRepository.findAllByUserOrderByCreatedAtDesc(user).stream()
                .map(this::toUserResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InquiryDto.UserResponse getMyInquiry(Long id) {
        User user = findCurrentUser();
        return toUserResponse(inquiryRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new NoSuchElementException("문의를 찾을 수 없습니다.")));
    }

    @Transactional(readOnly = true)
    public List<InquiryDto.AdminResponse> getAllInquiries() {
        return inquiryRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InquiryDto.AdminResponse getInquiry(Long id) {
        return toAdminResponse(findInquiry(id));
    }

    @Transactional
    public InquiryDto.AdminResponse answer(Long id, InquiryDto.AnswerRequest request) {
        Inquiry inquiry = findInquiryForUpdate(id);
        User admin = findCurrentUser();
        String answer = normalizeRequired(request.getAnswer(), "답변 내용은 비어있을 수 없습니다.");
        appendAdminMessage(inquiry, admin, answer);
        inquiryRepository.saveAndFlush(inquiry);
        return toAdminResponse(inquiry);
    }

    @Transactional(readOnly = true)
    public InquiryMessageDto.ConversationResponse getMyMessages(
            Long id,
            Long beforeId,
            Long afterId,
            Integer limit) {
        Inquiry inquiry = findOwnedInquiry(id);
        return getConversation(inquiry, beforeId, afterId, limit);
    }

    @Transactional(readOnly = true)
    public InquiryMessageDto.ConversationResponse getAdminMessages(
            Long id,
            Long beforeId,
            Long afterId,
            Integer limit) {
        return getConversation(findInquiry(id), beforeId, afterId, limit);
    }

    @Transactional
    public InquiryMessageDto.Response addUserMessage(Long id, InquiryMessageDto.CreateRequest request) {
        User user = findCurrentUser();
        Inquiry inquiry = findOwnedInquiryForUpdate(id);
        String content = normalizeRequired(request.getContent(), "메시지 내용은 비어있을 수 없습니다.");
        if (inquiry.getStatus() == InquiryStatus.RESOLVED) {
            throw new IllegalArgumentException("해결된 문의에는 메시지를 작성할 수 없습니다.");
        }

        InquiryMessage message = inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(user)
                .senderRole(InquiryMessageRole.USER)
                .content(content)
                .build());
        inquiry.setStatus(InquiryStatus.RECEIVED);
        inquiryRepository.saveAndFlush(inquiry);
        return toMessageResponse(message);
    }

    @Transactional
    public InquiryMessageDto.Response addAdminMessage(Long id, InquiryMessageDto.CreateRequest request) {
        User admin = findCurrentUser();
        Inquiry inquiry = findInquiryForUpdate(id);
        String content = normalizeRequired(request.getContent(), "메시지 내용은 비어있을 수 없습니다.");
        InquiryMessage message = appendAdminMessage(inquiry, admin, content);
        inquiryRepository.saveAndFlush(inquiry);
        return toMessageResponse(message);
    }

    @Transactional
    public InquiryDto.AdminResponse updateStatus(Long id, InquiryDto.StatusRequest request) {
        Inquiry inquiry = findInquiryForUpdate(id);
        if (request.getStatus() == InquiryStatus.ANSWERED) {
            throw new IllegalArgumentException("답변 완료 상태는 관리자 답변 작성 후 자동으로 설정됩니다.");
        }
        inquiry.setStatus(request.getStatus());
        return toAdminResponse(inquiry);
    }

    private Inquiry findInquiry(Long id) {
        return inquiryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("문의를 찾을 수 없습니다."));
    }

    private Inquiry findInquiryForUpdate(Long id) {
        return inquiryRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("문의를 찾을 수 없습니다."));
    }

    private Inquiry findOwnedInquiry(Long id) {
        User user = findCurrentUser();
        return inquiryRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new NoSuchElementException("문의를 찾을 수 없습니다."));
    }

    private Inquiry findOwnedInquiryForUpdate(Long id) {
        User user = findCurrentUser();
        return inquiryRepository.findByIdAndUserForUpdate(id, user)
                .orElseThrow(() -> new NoSuchElementException("문의를 찾을 수 없습니다."));
    }

    private InquiryMessageDto.ConversationResponse getConversation(
            Inquiry inquiry,
            Long beforeId,
            Long afterId,
            Integer requestedLimit) {
        if (beforeId != null && afterId != null) {
            throw new IllegalArgumentException("beforeId와 afterId를 동시에 사용할 수 없습니다.");
        }

        int limit = normalizeMessagePageSize(requestedLimit);
        Pageable pageable = PageRequest.of(0, limit + 1);
        List<InquiryMessage> loadedMessages;
        boolean hasOlderMessages = false;

        if (afterId != null) {
            loadedMessages = inquiryMessageRepository
                    .findByInquiryAndIdGreaterThanOrderByCreatedAtAscIdAsc(inquiry, afterId, pageable);
        } else if (beforeId != null) {
            loadedMessages = inquiryMessageRepository
                    .findByInquiryAndIdLessThanOrderByCreatedAtDescIdDesc(inquiry, beforeId, pageable);
            hasOlderMessages = loadedMessages.size() > limit;
            loadedMessages = trimAndReverse(loadedMessages, limit);
        } else {
            loadedMessages = inquiryMessageRepository
                    .findByInquiryOrderByCreatedAtDescIdDesc(inquiry, pageable);
            hasOlderMessages = loadedMessages.size() > limit;
            loadedMessages = trimAndReverse(loadedMessages, limit);
        }

        if (loadedMessages.size() > limit) {
            loadedMessages = new ArrayList<>(loadedMessages.subList(0, limit));
        }

        return InquiryMessageDto.ConversationResponse.builder()
                .status(inquiry.getStatus())
                .messages(loadedMessages.stream().map(this::toMessageResponse).toList())
                .hasOlderMessages(hasOlderMessages)
                .build();
    }

    private List<InquiryMessage> trimAndReverse(List<InquiryMessage> messages, int limit) {
        List<InquiryMessage> trimmed = new ArrayList<>(messages.subList(0, Math.min(messages.size(), limit)));
        Collections.reverse(trimmed);
        return trimmed;
    }

    private int normalizeMessagePageSize(Integer requestedLimit) {
        if (requestedLimit == null) {
            return DEFAULT_MESSAGE_PAGE_SIZE;
        }
        if (requestedLimit < 1 || requestedLimit > MAX_MESSAGE_PAGE_SIZE) {
            throw new IllegalArgumentException("메시지 조회 개수는 1개 이상 100개 이하여야 합니다.");
        }
        return requestedLimit;
    }

    private InquiryMessage appendAdminMessage(Inquiry inquiry, User admin, String content) {
        if (inquiry.getStatus() == InquiryStatus.RESOLVED) {
            throw new IllegalArgumentException("해결된 문의에 답변하려면 먼저 문의 상태를 확인 중으로 변경해주세요.");
        }
        InquiryMessage message = inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(admin)
                .senderRole(InquiryMessageRole.ADMIN)
                .content(content)
                .build());
        inquiry.setAdminAnswer(content);
        inquiry.setAnsweredBy(admin);
        inquiry.setAnsweredAt(java.time.Instant.now());
        inquiry.setStatus(InquiryStatus.ANSWERED);
        return message;
    }

    private User findCurrentUser() {
        return userRepository.findById(currentUserProvider.getCurrentUserId())
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private InquiryDto.UserResponse toUserResponse(Inquiry inquiry) {
        return InquiryDto.UserResponse.builder()
                .id(inquiry.getId())
                .title(inquiry.getTitle())
                .content(inquiry.getContent())
                .status(inquiry.getStatus())
                .adminAnswer(inquiry.getAdminAnswer())
                .createdAt(inquiry.getCreatedAt())
                .updatedAt(inquiry.getUpdatedAt())
                .answeredAt(inquiry.getAnsweredAt())
                .build();
    }

    private InquiryDto.AdminResponse toAdminResponse(Inquiry inquiry) {
        User user = inquiry.getUser();
        User answeredBy = inquiry.getAnsweredBy();
        return InquiryDto.AdminResponse.builder()
                .id(inquiry.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .title(inquiry.getTitle())
                .content(inquiry.getContent())
                .status(inquiry.getStatus())
                .adminAnswer(inquiry.getAdminAnswer())
                .answeredByEmail(answeredBy == null ? null : answeredBy.getEmail())
                .createdAt(inquiry.getCreatedAt())
                .updatedAt(inquiry.getUpdatedAt())
                .answeredAt(inquiry.getAnsweredAt())
                .build();
    }

    private InquiryMessageDto.Response toMessageResponse(InquiryMessage message) {
        return InquiryMessageDto.Response.builder()
                .id(message.getId())
                .senderRole(message.getSenderRole())
                .content(message.getContent())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
