package com.churchmanager.dto.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventResponseDTO {

    private UUID id;
    private String title;
    private String description;
    private String eventType;
    private LocalDateTime startDatetime;
    private LocalDateTime endDatetime;
    private String location;
    private String address;
    private Integer capacity;
    private Boolean isPublic;
    private String status;

    private UUID churchId;

    // Criado por
    private UUID createdById;
    private String createdByName;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
