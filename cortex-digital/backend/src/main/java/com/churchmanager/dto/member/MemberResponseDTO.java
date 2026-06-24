package com.churchmanager.dto.member;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MemberResponseDTO {

    private UUID id;
    private String fullName;
    private String cpf;
    private String phone;
    private String whatsapp;
    private String email;
    private String address;
    private String city;
    private String state;
    private String zipCode;
    private LocalDate birthDate;
    private Integer age;
    private String maritalStatus;
    private LocalDate baptismDate;
    private String ministryRole;
    private String memberType;
    private String status;
    private String notes;
    private String photoUrl;

    /**
     * Atributos dinâmicos específicos por nicho (JSONB).
     */
    private java.util.Map<String, Object> customData;

    // Relacionamentos
    private UUID tenantId;
    private List<SmallGroupInfo> smallGroups;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SmallGroupInfo {
        private UUID id;
        private String name;
        private String role; // "leader", "co_leader", "member"
        private LocalDate joinedAt;
    }
}
