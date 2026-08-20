package com.grasswatch.backend.service;

import com.grasswatch.backend.domain.TargetGroup;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.dto.TargetGroupDto;
import com.grasswatch.backend.exception.DuplicateResourceException;
import com.grasswatch.backend.repository.MonitorTargetRepository;
import com.grasswatch.backend.repository.TargetGroupRepository;
import com.grasswatch.backend.repository.UserRepository;
import com.grasswatch.backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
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
    private final CurrentUserProvider currentUserProvider;
    private final CacheInvalidationService cacheInvalidationService;

    @Transactional
    public void createGroup(TargetGroupDto.Request request) {
        Long userId = currentUserProvider.getCurrentUserId();
        String name = request.getName() != null ? request.getName().trim() : "";
        if (name.isEmpty()) {
            throw new IllegalArgumentException("그룹 이름은 비어있을 수 없습니다.");
        }

        User user = findCurrentUser(userId);
        if (targetGroupRepository.existsByOwnerAndName(user, name)) {
            throw new DuplicateResourceException("이미 동일한 이름의 그룹이 존재합니다: " + name);
        }
        targetGroupRepository.save(TargetGroup.builder().name(name).owner(user).build());
        cacheInvalidationService.evictUserTargetsAfterCommit(userId);
    }

    @Transactional(readOnly = true)
    public List<TargetGroupDto.Response> getGroups() {
        User user = findCurrentUser(currentUserProvider.getCurrentUserId());
        List<TargetGroupDto.Response> responses = new ArrayList<>();
        for (TargetGroup group : targetGroupRepository.findAllByOwnerOrderByIdAsc(user)) {
            responses.add(TargetGroupDto.Response.builder()
                    .id(group.getId())
                    .name(group.getName())
                    .targetCount(monitorTargetRepository.countByGroup(group))
                    .build());
        }
        return responses;
    }

    @Transactional
    public void updateGroup(Long id, TargetGroupDto.Request request) {
        Long userId = currentUserProvider.getCurrentUserId();
        String name = request.getName() != null ? request.getName().trim() : "";
        if (name.isEmpty()) {
            throw new IllegalArgumentException("그룹 이름은 비어있을 수 없습니다.");
        }

        User user = findCurrentUser(userId);
        TargetGroup group = targetGroupRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));
        if (targetGroupRepository.existsByOwnerAndNameAndIdNot(user, name, id)) {
            throw new DuplicateResourceException("이미 동일한 이름의 그룹이 존재합니다: " + name);
        }
        group.setName(name);
        targetGroupRepository.save(group);
        cacheInvalidationService.evictUserTargetsAfterCommit(userId);
    }

    @Transactional
    public void deleteGroup(Long id) {
        Long userId = currentUserProvider.getCurrentUserId();
        User user = findCurrentUser(userId);
        TargetGroup group = targetGroupRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NoSuchElementException("그룹을 찾을 수 없습니다."));

        monitorTargetRepository.clearGroupByGroup(group);
        targetGroupRepository.delete(group);
        cacheInvalidationService.evictUserTargetsAfterCommit(userId);
    }

    private User findCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다."));
    }
}
