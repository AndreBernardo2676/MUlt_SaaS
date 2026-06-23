package com.churchmanager.entity;

import com.churchmanager.entity.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "members", indexes = {
    @Index(name = "idx_members_church_id", columnList = "church_id"),
    @Index(name = "idx_members_status", columnList = "status"),
    @Index(name = "idx_members_type", columnList = "member_type")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Member extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "church_id", nullable = false)
    private Tenant church;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Builder.Default private String cpf = "";
    @Builder.Default private String phone = "";
    @Builder.Default private String whatsapp = "";
    @Builder.Default private String email = "";
    @Builder.Default private String address = "";
    @Builder.Default private String city = "";
    @Builder.Default private String state = "";
    @Column(name = "zip_code") @Builder.Default private String zipCode = "";

    @Column(name = "birth_date") private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status")
    @Builder.Default
    private MaritalStatus maritalStatus = MaritalStatus.SINGLE;

    @Column(name = "baptism_date") private LocalDate baptismDate;

    @Column(name = "ministry_role") @Builder.Default private String ministryRole = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "member_type", nullable = false)
    @Builder.Default
    private MemberType memberType = MemberType.VISITOR;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MemberStatus status = MemberStatus.ACTIVE;

    @Builder.Default private String notes = "";
    @Column(name = "photo_url") private String photoUrl;
}
