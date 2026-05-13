package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.service.MonitorTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/targets")
@RequiredArgsConstructor
public class MonitorTargetController {

    private final MonitorTargetService monitorTargetService;

    // 모니터링 대상 등록
    @PostMapping
    public ResponseEntity<Void> addTarget(@RequestBody MonitorTargetDto.Request request) {
        monitorTargetService.addTarget(request);
        return ResponseEntity.ok().build();
    }

    // 사용자가 등록한 모든 모니터링 대상 목록 조회
    @GetMapping
    public ResponseEntity<List<MonitorTargetDto.Response>> getTargets() {
        return ResponseEntity.ok(monitorTargetService.getTargets());
    }

    // 특정 대상의 상세 정보 조회
    @GetMapping("/{id}/detail")
    public ResponseEntity<MonitorTargetDto.DetailResponse> getTargetDetail(@PathVariable String id) {
        return ResponseEntity.ok(monitorTargetService.getTargetDetail(id));
    }

    // 모니터링 대상 정보 수정
    @PutMapping("/{id}")
    public ResponseEntity<Void> updateTarget(@PathVariable Long id, @RequestBody MonitorTargetDto.Request request) {
        monitorTargetService.updateTarget(id, request);
        return ResponseEntity.ok().build();
    }

    // 모니터링 대상에서 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTarget(@PathVariable Long id) {
        monitorTargetService.deleteTarget(id);
        return ResponseEntity.ok().build();
    }
}
