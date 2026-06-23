package com.churchmanager.dto.dashboard;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecentActivityDTO {

    private List<RecentMember> recentMembers;
    private List<RecentTransaction> recentTransactions;
    private List<UpcomingEvent> upcomingEvents;
    private List<UpcomingSchedule> upcomingSchedules;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RecentMember {
        private UUID id;
        private String fullName;
        private String memberType;
        private String status;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RecentTransaction {
        private UUID id;
        private String description;
        private String type;
        private BigDecimal amount;
        private String categoryName;
        private LocalDate referenceDate;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpcomingEvent {
        private UUID id;
        private String title;
        private String eventType;
        private LocalDateTime startDatetime;
        private String location;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpcomingSchedule {
        private UUID id;
        private String departmentName;
        private String memberName;
        private String role;
        private LocalDate scheduledDate;
    }
}
