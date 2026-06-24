package com.churchmanager.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ministry_department_members",
    uniqueConstraints = @UniqueConstraint(columnNames = {"department_id", "member_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryDepartmentMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private MinistryDepartment department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Customer member;

    /** Função/posição do membro no departamento (ex.: Vocal, Guitarra, Mídia, Intercessor) */
    @Column(name = "role_position")
    @Builder.Default
    private String rolePosition = "";

    @Column(name = "joined_at")
    @Builder.Default
    private LocalDate joinedAt = LocalDate.now();

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
