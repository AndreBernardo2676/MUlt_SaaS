package com.churchmanager.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventRequestDTO {

    @NotBlank(message = "O título é obrigatório.")
    private String title;

    private String description;

    @NotNull(message = "O tipo de evento é obrigatório.")
    private String eventType; // worship, conference, seminar, meeting, rehearsal, event, other

    @NotNull(message = "A data/hora de início é obrigatória.")
    private LocalDateTime startDatetime;

    private LocalDateTime endDatetime;

    @NotBlank(message = "A localização é obrigatória.")
    private String location;

    private String address;

    private Integer capacity;

    private Boolean isPublic;

    private String status; // scheduled, ongoing, completed, cancelled
}
