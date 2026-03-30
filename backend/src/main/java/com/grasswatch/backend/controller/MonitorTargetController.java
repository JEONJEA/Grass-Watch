package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.MonitorTargetDto;
import com.grasswatch.backend.service.MonitorTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/targets")
@RequiredArgsConstructor
public class MonitorTargetController {

    private final MonitorTargetService monitorTargetService;

    // 모니터링 대상 등록
    @PostMapping
    public Mono<ResponseEntity<Void>> addTarget(@RequestBody MonitorTargetDto.Request request) {
        return monitorTargetService.addTarget(request)
                .then(Mono.just(ResponseEntity.ok().build()));
    }

    // 사용자가 등록한 모든 모니터링 대상 목록 조회
    @GetMapping
    public Mono<ResponseEntity<List<MonitorTargetDto.Response>>> getTargets() {
        return monitorTargetService.getTargets()
                .map(ResponseEntity::ok);
    }
    
    // 특정 대상의 상세 정보 조회
    @GetMapping("/{id}/detail")
    public Mono<ResponseEntity<MonitorTargetDto.DetailResponse>> getTargetDetail(@PathVariable String id) {
        return monitorTargetService.getTargetDetail(id)
                .map(ResponseEntity::ok);
    }

    // 모니터링 대상 정보 수정
    @PutMapping("/{id}")
    public Mono<ResponseEntity<Void>> updateTarget(@PathVariable Long id, @RequestBody MonitorTargetDto.Request request) {
        return monitorTargetService.updateTarget(id, request)
                .then(Mono.just(ResponseEntity.ok().build()));
    }

    // 모니터링 대상에서 삭제
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteTarget(@PathVariable Long id) {
        return monitorTargetService.deleteTarget(id)
                .then(Mono.just(ResponseEntity.ok().build()));
    }
}
