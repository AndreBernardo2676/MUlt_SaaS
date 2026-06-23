package com.churchmanager.dto.dashboard;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistriesSummaryDTO {

    private long totalDepartments;
    private long activeDepartments;
    private long totalMembersInDepartments;
    private double avgMembersPerDepartment;
    private long departmentsWithoutLeader;
    private long totalSchedules;
    private long upcomingSchedules;

    private List<DepartmentInfo> departments;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DepartmentInfo {
        private String name;
        private String color;
        private String leaderName;
        private long memberCount;
        private Boolean isActive;
    }
}
