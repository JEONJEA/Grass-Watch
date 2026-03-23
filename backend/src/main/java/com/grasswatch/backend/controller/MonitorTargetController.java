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

    @PostMapping
    public Mono<ResponseEntity<Void>> addTarget(@RequestBody MonitorTargetDto.Request request) {
        return monitorTargetService.addTarget(request)
                .then(Mono.just(ResponseEntity.ok().build()));
    }

    @GetMapping
    public Mono<ResponseEntity<List<MonitorTargetDto.Response>>> getTargets() {
        return monitorTargetService.getTargets()
                .map(ResponseEntity::ok);
    }

    @GetMapping("/{id}/detail")
    public Mono<ResponseEntity<MonitorTargetDto.DetailResponse>> getTargetDetail(@PathVariable String id) {
        return monitorTargetService.getTargetDetail(id)
                .map(ResponseEntity::ok);
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteTarget(@PathVariable Long id) {
        return monitorTargetService.deleteTarget(id)
                .then(Mono.just(ResponseEntity.ok().build()));
    }
}
