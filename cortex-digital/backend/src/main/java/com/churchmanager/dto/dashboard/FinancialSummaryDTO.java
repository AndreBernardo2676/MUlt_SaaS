package com.churchmanager.dto.dashboard;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialSummaryDTO {

    // ===== Mês atual =====
    private BigDecimal incomeThisMonth;
    private BigDecimal expenseThisMonth;
    private BigDecimal balanceThisMonth;

    // ===== Mês anterior =====
    private BigDecimal incomePreviousMonth;
    private BigDecimal expensePreviousMonth;
    private BigDecimal balancePreviousMonth;

    // ===== Ano corrente =====
    private BigDecimal incomeThisYear;
    private BigDecimal expenseThisYear;
    private BigDecimal balanceThisYear;

    // ===== Crescimento =====
    private double incomeGrowthPercent;
    private double expenseGrowthPercent;

    // ===== Distribuição por categoria (mês atual) =====
    private List<CategoryAmount> topIncomeCategories;
    private List<CategoryAmount> topExpenseCategories;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CategoryAmount {
        private String categoryName;
        private String color;
        private BigDecimal amount;
        private long transactionCount;
    }
}
