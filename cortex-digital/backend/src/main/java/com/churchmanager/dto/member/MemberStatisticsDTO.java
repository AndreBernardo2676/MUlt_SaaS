package com.churchmanager.dto.member;

import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MemberStatisticsDTO {

    private long totalMembers;
    private long activeMembers;
    private long inactiveMembers;
    private long visitors;
    private long congregants;
    private long fullMembers;
    private long membersWithBaptism;
    private long membersWithoutGroup;
    private long birthdaysThisMonth;

    private List<TypeCount> byType;
    private List<TypeCount> byMaritalStatus;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TypeCount {
        private String type;
        private long count;
    }
}
