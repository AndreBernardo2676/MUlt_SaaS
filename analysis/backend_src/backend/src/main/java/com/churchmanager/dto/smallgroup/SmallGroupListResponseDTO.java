package com.churchmanager.dto.smallgroup;

import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupListResponseDTO {

    private UUID id;
    private String name;
    private String leaderName;
    private String meetingDay;
    private String meetingTime;
    private long memberCount;
    private Integer capacity;
    private String status;
}
