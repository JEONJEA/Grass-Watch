package com.grasswatch.backend.service;

import com.grasswatch.backend.client.ExternalApiClient;
import com.grasswatch.backend.domain.MonitorTarget;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.TargetGroupRepository;
import com.grasswatch.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitorTargetServiceTest {

    @Mock MonitorTargetRepository monitorTargetRepository;
    @Mock TargetGroupRepository targetGroupRepository;
    @Mock UserRepository userRepository;
    @Mock ExternalApiClient externalApiClient;
    @Mock StringRedisTemplate redisTemplate;
    @Mock tools.jackson.databind.ObjectMapper objectMapper;
    @Mock CacheInvalidationService cacheInvalidationService;

    @InjectMocks MonitorTargetService monitorTargetService;

    private User currentUser;

    @BeforeEach
    void setUpAuthentication() {
        currentUser = User.builder().id(10L).email("owner@example.com").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(currentUser.getEmail(), ""));
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addTargetRejectsGroupNotOwnedByCurrentUser() {
        MonitorTargetDto.Request request = MonitorTargetDto.Request.builder()
                .name("target")
                .githubId("octocat")
                .groupId(99L)
                .build();
        when(targetGroupRepository.findByIdAndOwner(99L, currentUser)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> monitorTargetService.addTarget(request));

        verify(monitorTargetRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateTargetRejectsGroupNotOwnedByCurrentUser() {
        MonitorTarget existing = MonitorTarget.builder()
                .id(1L)
                .name("target")
                .githubId("octocat")
                .owner(currentUser)
                .build();
        MonitorTargetDto.Request request = MonitorTargetDto.Request.builder()
                .name("target")
                .githubId("octocat")
                .groupId(99L)
                .build();
        when(monitorTargetRepository.findByIdAndOwner(1L, currentUser)).thenReturn(Optional.of(existing));
        when(targetGroupRepository.findByIdAndOwner(99L, currentUser)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> monitorTargetService.updateTarget(1L, request));

        verify(monitorTargetRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
