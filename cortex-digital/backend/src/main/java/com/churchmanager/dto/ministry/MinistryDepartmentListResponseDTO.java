package com.churchmanager.dto.ministry;

import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryDepartmentListResponseDTO {

    private UUID id;
    private String name;
    private String color;
    private String icon;
    private String leaderName;
    private long memberCount;
    private Boolean isActive;
}
