package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.TargetGroupDto;
import com.grasswatch.backend.exception.DuplicateResourceException;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.TargetGroupRepository;
import com.grasswatch.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class TargetGroupService {

    private final TargetGroupRepository targetGroupRepository;
    private final MonitorTargetRepository monitorTargetRepository;
    private final UserRepository userRepository;
    private final CacheInvalidationService cacheInvalidationService;

    /**
     * 새 그룹 생성
     */
    @Transactional
    public void createGroup(TargetGroupDto.Request request) {
        String email = getCurrentEmail();
        String name = request.getName() != null ? request.getName().trim() : "";

        if (name.isEmpty()) {
            throw new IllegalArgumentException("그룹 이름은 비어있을 수 없습니다.");
        }

        User user = findUserByEmail(email);

        if (targetGroupRepository.existsByOwnerAndName(user, name)) {
            throw new DuplicateResourceException("이미 동일한 이름의 그룹이 존재합니다: " + name);
        }

        TargetGroup group = TargetGroup.builder()
                .name(name)
                .owner(user)
                .build();
        targetGroupRepository.save(group);
    }

    /**
     * 사용자의 그룹 목록 조회 (각 그룹별 타겟 수 포함)
     */
    @Transactional(readOnly = true)
    public List<TargetGroupDto.Response> getGroups() {
        String email = getCurrentEmail();
        User user = findUserByEmail(email);

        List<TargetGroup> groups = targetGroupRepository.findAllByOwnerOrderByIdAsc(user);
        List<TargetGroupDto.Response> responses = new ArrayList<>();

        for (TargetGroup group : groups) {
            long count = monitorTargetRepository.countByGroup(group);
            responses.add(TargetGroupDto.Response.builder()
                    .id(group.getId())
                    .name(group.getName())
                    .targetCount(count)
                    .build());
        }
        return responses;
    }

    /**
     * 그룹 이름 수정
     */
    @Transactional
    public void updateGroup(Long id, TargetGroupDto.Request request) {
        String email = getCurrentEmail();
        String name = request.getName() != null ? request.getName().trim() : "";

        if (name.isEmpty()) {
            throw new IllegalArgumentException("그룹 이름은 비어있을 수 없습니다.");
        }

        User user = findUserByEmail(email);
        TargetGroup group = targetGroupRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));
        if (targetGroupRepository.existsByOwnerAndNameAndIdNot(user, name, id)) {
            throw new DuplicateResourceException("이미 동일한 이름의 그룹이 존재합니다: " + name);
        }

        group.setName(name);
        targetGroupRepository.save(group);
        cacheInvalidationService.evictUserTargetsAfterCommit(user.getId());
    }

    /**
     * 그룹 삭제 (소속 타겟들의 그룹을 null로 해제)
     */
    @Transactional
    public void deleteGroup(Long id) {
        String email = getCurrentEmail();
        User user = findUserByEmail(email);
        TargetGroup group = targetGroupRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));

        // 소속 타겟들의 그룹을 null로 해제
        monitorTargetRepository.clearGroupByGroup(group);

        targetGroupRepository.delete(group);
        cacheInvalidationService.evictUserTargetsAfterCommit(user.getId());
    }

    // ========== Helper Methods ==========

    private String getCurrentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));
    }

}
