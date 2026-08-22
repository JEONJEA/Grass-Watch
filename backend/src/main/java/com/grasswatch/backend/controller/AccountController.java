package com.grasswatch.backend.controller;

import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.AuthDto;
import com.grasswatch.backend.repository.UserRepository;
import com.grasswatch.backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final CurrentUserProvider currentUserProvider;
    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<AuthDto.MeResponse> getCurrentUser() {
        User user = userRepository.findById(currentUserProvider.getCurrentUserId())
                .orElseThrow(() -> new java.util.NoSuchElementException("사용자를 찾을 수 없습니다."));
        List<String> authorities = user.getAuthorities() == null
                ? List.of()
                : user.getAuthorities().stream().sorted().toList();
        return ResponseEntity.ok(new AuthDto.MeResponse(
                user.getId(),
                user.getEmail(),
                user.getLoginType().name(),
                authorities,
                authorities.contains("ROLE_ADMIN")));
    }
}
