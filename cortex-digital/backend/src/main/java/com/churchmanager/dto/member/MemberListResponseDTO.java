package com.churchmanager.dto.member;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MemberListResponseDTO {

    private UUID id;
    private String fullName;
    private String phone;
    private String email;
    private String memberType;
    private String status;
    private String ministryRole;
    private LocalDate baptismDate;
    private String photoUrl;
    private Integer age;
    private LocalDateTime createdAt;
}
