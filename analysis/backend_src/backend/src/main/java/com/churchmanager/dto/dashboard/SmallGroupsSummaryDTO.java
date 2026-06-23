package com.churchmanager.dto.dashboard;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupsSummaryDTO {

    private long totalGroups;
    private long activeGroups;
    private long totalMembersInGroups;
    private double avgMembersPerGroup;
    private long groupsWithoutLeader;

    private List<StatusCount> byStatus;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StatusCount {
        private String status;
        private long count;
    }
}
