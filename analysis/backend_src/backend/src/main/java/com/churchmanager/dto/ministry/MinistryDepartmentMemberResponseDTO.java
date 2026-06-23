package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryDepartmentMemberResponseDTO {

    private UUID id;
    private UUID memberId;
    private String memberName;
    private String rolePosition;
    private LocalDate joinedAt;
    private Boolean isActive;
}
