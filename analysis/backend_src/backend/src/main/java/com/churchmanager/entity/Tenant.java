package com.churchmanager.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tenants")
@Enumerated(EnumType.STRING)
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

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
