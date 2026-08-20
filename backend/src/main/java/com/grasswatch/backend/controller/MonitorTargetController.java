package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.service.MonitorTargetService;
import com.grasswatch.backend.service.RateLimitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.security.Principal;
import java.time.Duration;

@RestController
@RequestMapping("/api/targets")
@RequiredArgsConstructor
public class MonitorTargetController {

    private final MonitorTargetService monitorTargetService;
    private final RateLimitService rateLimitService;

    // 모니터링 대상 등록
    @PostMapping
    public ResponseEntity<Void> addTarget(@Valid @RequestBody MonitorTargetDto.Request request,
                                          Principal principal) {
        rateLimitService.check("target-write", principal.getName(), 20, Duration.ofMinutes(1));
        monitorTargetService.addTarget(request);
        return ResponseEntity.ok().build();
    }

    // 사용자가 등록한 모든 모니터링 대상 목록 조회
    @GetMapping
    public ResponseEntity<List<MonitorTargetDto.Response>> getTargets(Principal principal) {
        rateLimitService.check("target-list", principal.getName(), 60, Duration.ofMinutes(1));
        return ResponseEntity.ok(monitorTargetService.getTargets());
    }

    // 특정 대상의 상세 정보 조회
    @GetMapping("/{id}/detail")
    public ResponseEntity<MonitorTargetDto.DetailResponse> getTargetDetail(@PathVariable String id,
                                                                           Principal principal) {
        rateLimitService.check("target-detail", principal.getName(), 30, Duration.ofMinutes(1));
        return ResponseEntity.ok(monitorTargetService.getTargetDetail(id));
    }

    // 모니터링 대상 정보 수정
    @PutMapping("/{id}")
    public ResponseEntity<Void> updateTarget(@PathVariable Long id,
                                             @Valid @RequestBody MonitorTargetDto.Request request,
                                             Principal principal) {
        rateLimitService.check("target-write", principal.getName(), 20, Duration.ofMinutes(1));
        monitorTargetService.updateTarget(id, request);
        return ResponseEntity.ok().build();
    }

    // 모니터링 대상에서 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTarget(@PathVariable Long id, Principal principal) {
        rateLimitService.check("target-write", principal.getName(), 20, Duration.ofMinutes(1));
        monitorTargetService.deleteTarget(id);
        return ResponseEntity.ok().build();
    }
}
