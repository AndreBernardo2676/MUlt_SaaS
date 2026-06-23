package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryScheduleListResponseDTO {

    private UUID id;
    private String departmentName;
    private String memberName;
    private String role;
    private String status;
    private LocalDate scheduledDate;
}
