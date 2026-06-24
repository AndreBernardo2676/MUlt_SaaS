package com.churchmanager.dto.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventListResponseDTO {

    private UUID id;
    private String title;
    private String eventType;
    private LocalDateTime startDatetime;
    private LocalDateTime endDatetime;
    private String location;
    private String status;
    private Boolean isPublic;
}
