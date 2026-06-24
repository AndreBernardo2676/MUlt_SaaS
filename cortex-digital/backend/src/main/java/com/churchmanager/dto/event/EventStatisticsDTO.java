package com.churchmanager.dto.event;

import lombok.*;

import java.util.List;
import java.util.Map;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventStatisticsDTO {

    private long totalEvents;
    private long upcomingEvents;
    private long pastEvents;
    private long cancelledEvents;

    // Distribuição por tipo de evento
    private List<TypeCount> byType;

    // Eventos por mês (últimos 6 meses)
    private List<MonthCount> byMonth;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TypeCount {
        private String type;
        private long count;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MonthCount {
        private String month;       // yyyy-MM
        private String monthLabel;  // ex: "jan/2026"
        private long count;
    }
}
