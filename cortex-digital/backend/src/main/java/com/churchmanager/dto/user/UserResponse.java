package com.churchmanager.dto.user;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private UUID id;
    private String fullName;
    private String email;
    private String phone;
    private String avatarUrl;
    private String role;
    private Boolean isActive;

    // ===== Tenant info (SaaS Multi-Tenant Multi-Nicho) =====
    private UUID tenantId;
    private String tenantName;
    private String tenantSlug;
    private String tenantLogoUrl;
    private String tenantPlan;
    /** Nicho de negócio do tenant (clinic, workshop, barbershop, ...) */
    private String businessType;

    // ===== DEPRECATED · aliases retidos por 1 release =====
    @Deprecated private UUID churchId;
    @Deprecated private String churchName;
    @Deprecated private String churchPlan;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
