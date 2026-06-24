package com.churchmanager.entity;

import com.churchmanager.entity.enums.BusinessType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Tenant · raiz do modelo multi-tenant da Cortex Digital.
 * Cada Tenant pertence a um {@link BusinessType} que determina o nicho de negócio.
 */
@Entity
@Table(name = "tenants", indexes = {
    @Index(name = "idx_tenants_slug", columnList = "slug"),
    @Index(name = "idx_tenants_business_type", columnList = "business_type")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Tenant extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(unique = true, nullable = false)
    private String slug;

    @Column(name = "logo_url")
    private String logoUrl;

    private String address;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String website;

    @Column(nullable = false)
    @Builder.Default
    private String plan = "free";

    @Enumerated(EnumType.STRING)
    @Column(name = "business_type", nullable = false, length = 30)
    @Builder.Default
    private BusinessType businessType = BusinessType.COMMERCIAL;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
