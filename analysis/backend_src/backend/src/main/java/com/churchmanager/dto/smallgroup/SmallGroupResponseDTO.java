package com.churchmanager.dto.smallgroup;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupResponseDTO {

    private UUID id;
    private String name;
    private String description;

    private UUID leaderId;
    private String leaderName;

    private UUID coLeaderId;
    private String coLeaderName;

    private String meetingDay;
    private String meetingTime;

    private String address;
    private String city;
    private String neighborhood;

    private Integer capacity;
    private String status;

    private long memberCount;

    private UUID churchId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
