package com.churchmanager.dto.ministry;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryStatisticsDTO {

    private long totalDepartments;
    private long activeDepartments;
    private long totalMembersInDepartments;
    private double averageMembersPerDepartment;
    private long departmentsWithoutLeader;
    private long totalSchedules;
    private long upcomingSchedules;

    private List<DepartmentCount> byDepartment;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DepartmentCount {
        private String departmentName;
        private long memberCount;
        private long scheduleCount;
    }
}
