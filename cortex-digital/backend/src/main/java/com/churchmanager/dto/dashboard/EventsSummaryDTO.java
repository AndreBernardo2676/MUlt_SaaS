package com.churchmanager.dto.dashboard;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventsSummaryDTO {

    private long totalEvents;
    private long upcomingEvents;
    private long pastEvents;
    private long cancelledEvents;
    private long eventsThisMonth;

    private List<UpcomingEvent> nextEvents;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpcomingEvent {
        private UUID id;
        private String title;
        private String eventType;
        private LocalDateTime startDatetime;
        private String location;
        private String status;
    }
}
