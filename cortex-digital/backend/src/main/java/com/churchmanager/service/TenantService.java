package com.churchmanager.service;

import com.churchmanager.dto.tenant.TenantResponseDTO;
import com.churchmanager.dto.tenant.TenantUpdateRequestDTO;
import com.churchmanager.entity.Tenant;
import com.churchmanager.exception.ResourceNotFoundException;
import com.churchmanager.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;

    @Transactional(readOnly = true)
    public TenantResponseDTO getCurrentTenant(UUID tenantId) {
        Tenant tenant = findOrThrow(tenantId);
        return mapToResponse(tenant);
    }

    @Transactional
    public TenantResponseDTO updateCurrentTenant(UUID tenantId, TenantUpdateRequestDTO request) {
        Tenant tenant = findOrThrow(tenantId);

        if (request.getName() != null && !request.getName().isBlank()) tenant.setName(request.getName().trim());
        if (request.getLogoUrl() != null) tenant.setLogoUrl(request.getLogoUrl());
        if (request.getAddress() != null) tenant.setAddress(request.getAddress());
        if (request.getCity() != null) tenant.setCity(request.getCity());
        if (request.getState() != null) tenant.setState(request.getState());
        if (request.getPhone() != null) tenant.setPhone(request.getPhone());
        if (request.getEmail() != null) tenant.setEmail(request.getEmail());
        if (request.getWebsite() != null) tenant.setWebsite(request.getWebsite());

        tenant = tenantRepository.save(tenant);
        log.info("Tenant atualizado: {} ({})", tenant.getName(), tenant.getId());
        return mapToResponse(tenant);
    }

    // ==================== Helpers ====================

    private Tenant findOrThrow(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));
    }

    public static TenantResponseDTO mapToResponse(Tenant t) {
        return TenantResponseDTO.builder()
                .id(t.getId())
                .name(t.getName())
                .slug(t.getSlug())
                .logoUrl(t.getLogoUrl())
                .address(t.getAddress())
                .city(t.getCity())
                .state(t.getState())
                .phone(t.getPhone())
                .email(t.getEmail())
                .website(t.getWebsite())
                .plan(t.getPlan())
                .businessType(t.getBusinessType() != null ? t.getBusinessType().getValue() : null)
                .isActive(t.getIsActive())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
