package com.grasswatch.backend.controller;

import com.grasswatch.backend.dto.TargetGroupDto;
import com.grasswatch.backend.service.TargetGroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class TargetGroupController {

    private final TargetGroupService targetGroupService;

    // 그룹 생성
    @PostMapping
    public ResponseEntity<Void> createGroup(@Valid @RequestBody TargetGroupDto.Request request) {
        targetGroupService.createGroup(request);
        return ResponseEntity.ok().build();
    }

    // 그룹 목록 조회
    @GetMapping
    public ResponseEntity<List<TargetGroupDto.Response>> getGroups() {
        return ResponseEntity.ok(targetGroupService.getGroups());
    }

    // 그룹 이름 수정
    @PutMapping("/{id}")
    public ResponseEntity<Void> updateGroup(@PathVariable Long id, @Valid @RequestBody TargetGroupDto.Request request) {
        targetGroupService.updateGroup(id, request);
        return ResponseEntity.ok().build();
    }

    // 그룹 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroup(@PathVariable Long id) {
        targetGroupService.deleteGroup(id);
        return ResponseEntity.ok().build();
    }
}
