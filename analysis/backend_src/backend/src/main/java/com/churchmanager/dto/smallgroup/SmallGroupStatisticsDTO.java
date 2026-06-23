package com.churchmanager.dto.smallgroup;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupStatisticsDTO {

    private long totalGroups;
    private long activeGroups;
    private long totalMembersInGroups;
    private double averageMembersPerGroup;
    private long groupsWithoutLeader;

    private List<StatusCount> byStatus;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StatusCount {
        private String status;
        private long count;
    }
}
