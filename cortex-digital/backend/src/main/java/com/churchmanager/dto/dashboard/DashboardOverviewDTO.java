package com.churchmanager.dto.dashboard;

import lombok.*;

import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DashboardOverviewDTO {

    // ===== Membros =====
    private long totalMembers;
    private long activeMembers;
    private long inactiveMembers;
    private long newMembersThisMonth;
    private double memberGrowthPercent;

    // ===== Financeiro =====
    private BigDecimal incomeThisMonth;
    private BigDecimal expenseThisMonth;
    private BigDecimal balanceThisMonth;
    private double financialGrowthPercent;

    // ===== Eventos =====
    private long totalEvents;
    private long upcomingEvents7Days;
    private long eventsThisMonth;

    // ===== Células / Grupos Pequenos =====
    private long totalSmallGroups;
    private long activeSmallGroups;
    private long membersInGroups;
    private long groupsWithoutLeader;
    private double avgMembersPerGroup;

    // ===== Ministérios =====
    private long totalMinistries;
    private long activeMinistries;
    private long membersInMinistries;
    private long upcomingSchedules7Days;
}
