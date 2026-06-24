package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryScheduleResponseDTO {

    private UUID id;
    private UUID departmentId;
    private String departmentName;
    private UUID eventId;
    private String eventTitle;
    private UUID memberId;
    private String memberName;
    private String role;
    private String status;
    private String notes;
    private LocalDate scheduledDate;
    private UUID tenantId;
    private LocalDateTime createdAt;
}
