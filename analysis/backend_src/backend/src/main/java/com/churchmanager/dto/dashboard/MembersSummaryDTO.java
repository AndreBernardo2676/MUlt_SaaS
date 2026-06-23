package com.churchmanager.dto.dashboard;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MembersSummaryDTO {

    private long totalMembers;
    private long activeMembers;
    private long inactiveMembers;
    private long newMembersThisMonth;
    private long birthdaysThisMonth;
    private long membersWithoutGroup;
    private long baptizedMembers;
    private double memberGrowthPercent;

    private List<TypeCount> byType;
    private List<TypeCount> byMaritalStatus;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TypeCount {
        private String type;
        private long count;
    }
}
