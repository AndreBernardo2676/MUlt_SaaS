package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.user.*;
import com.churchmanager.entity.UserProfile;
import com.churchmanager.entity.enums.UserRole;
import com.churchmanager.exception.*;
import com.churchmanager.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

import static com.churchmanager.service.AuthService.mapToUserResponse;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserProfileRepository userProfileRepository;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(UUID tenantId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("fullName"));
        Page<UserProfile> usersPage = userProfileRepository.findAllByTenantId(tenantId, pageable);

        return PageResponse.<UserResponse>builder()
                .content(usersPage.getContent().stream()
                        .map(AuthService::mapToUserResponse)
                        .collect(Collectors.toList()))
                .page(usersPage.getNumber())
                .size(usersPage.getSize())
                .totalElements(usersPage.getTotalElements())
                .totalPages(usersPage.getTotalPages())
                .first(usersPage.isFirst())
                .last(usersPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID userId, UUID tenantId) {
        UserProfile user = userProfileRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));
        return mapToUserResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UUID tenantId, UserUpdateRequest request) {
        UserProfile user = userProfileRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));

        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getEmail() != null) user.setEmail(request.getEmail());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());
        if (request.getIsActive() != null) user.setIsActive(request.getIsActive());

        user = userProfileRepository.save(user);
        log.info("User {} updated by church {}", userId, tenantId);
        return mapToUserResponse(user);
    }

    @Transactional
    public void deleteUser(UUID userId, UUID tenantId) {
        UserProfile user = userProfileRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));
        user.setIsActive(false);
        userProfileRepository.save(user);
        log.info("User {} deactivated by church {}", userId, tenantId);
    }

    @Transactional
    public UserResponse updateUserRole(UUID userId, UUID tenantId, RoleUpdateRequest request) {
        UserProfile user = userProfileRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));

        try {
            UserRole newRole = UserRole.fromValue(request.getRole());
            user.setRole(newRole);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Role inválido: " + request.getRole() +
                    ". Valores aceitos: admin, pastor, treasurer, secretary, leader, reception, viewer");
        }

        user = userProfileRepository.save(user);
        log.info("User {} role changed to {} by church {}", userId, request.getRole(), tenantId);
        return mapToUserResponse(user);
    }
}
