package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryDepartmentResponseDTO {

    private UUID id;
    private String name;
    private String description;
    private String color;
    private String icon;
    private UUID leaderId;
    private String leaderName;
    private Boolean isActive;
    private long memberCount;
    private UUID tenantId;
    private LocalDateTime createdAt;
}
