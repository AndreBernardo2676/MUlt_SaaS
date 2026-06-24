package com.churchmanager.dto.event;

import lombok.*;

import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventFilterDTO {

    private String search;          // busca por título ou descrição
    private LocalDate startDate;    // data inicial (startDatetime >=)
    private LocalDate endDate;      // data final (startDatetime <=)
    private String eventType;       // worship, conference, seminar, meeting, etc.
    private String status;          // scheduled, ongoing, completed, cancelled
    private String sortBy;          // campo de ordenação
    private String sortDir;         // asc ou desc
}
