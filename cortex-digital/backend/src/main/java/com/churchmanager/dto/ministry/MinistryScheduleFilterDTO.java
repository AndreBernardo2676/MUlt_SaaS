package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryScheduleFilterDTO {

    private UUID departmentId;
    private UUID memberId;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private String search;
    private String sortBy;
    private String sortDir;
}
