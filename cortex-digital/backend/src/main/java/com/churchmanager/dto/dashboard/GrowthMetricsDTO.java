package com.churchmanager.dto.dashboard;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GrowthMetricsDTO {

    // ===== Crescimento de membros =====
    private long newMembersCurrentMonth;
    private long newMembersPreviousMonth;
    private double memberGrowthPercent;

    // ===== Crescimento financeiro =====
    private BigDecimal incomeCurrentMonth;
    private BigDecimal incomePreviousMonth;
    private double incomeGrowthPercent;
    private BigDecimal expenseCurrentMonth;
    private BigDecimal expensePreviousMonth;

    // ===== Evolução mensal (últimos 12 meses) =====
    private List<MonthlyCount> membersByMonth;
    private List<MonthlyFinancial> financialByMonth;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MonthlyCount {
        private String month;      // "2026-05"
        private String monthLabel; // "mai/2026"
        private long count;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MonthlyFinancial {
        private String month;
        private String monthLabel;
        private BigDecimal income;
        private BigDecimal expense;
        private BigDecimal balance;
    }
}
