package com.churchmanager.dto.financial;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialDashboardDTO {

    // Totais do mês atual
    private BigDecimal currentMonthIncome;
    private BigDecimal currentMonthExpense;
    private BigDecimal currentMonthBalance;

    // Totais do ano atual
    private BigDecimal currentYearIncome;
    private BigDecimal currentYearExpense;
    private BigDecimal currentYearBalance;

    // Saldo geral acumulado
    private BigDecimal totalBalance;

    // Top 5 categorias de receita e despesa
    private List<CategoryAmount> topIncomeCategories;
    private List<CategoryAmount> topExpenseCategories;

    // Evolução mensal (últimos 12 meses)
    private List<MonthlyEvolution> monthlyEvolution;

    // Distribuição por categoria (todas)
    private List<CategoryAmount> incomeByCategory;
    private List<CategoryAmount> expenseByCategory;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CategoryAmount {
        private String categoryId;
        private String categoryName;
        private String color;
        private BigDecimal amount;
        private long count;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MonthlyEvolution {
        private String month;       // formato "yyyy-MM"
        private String monthLabel;  // formato "Jan/2025"
        private BigDecimal income;
        private BigDecimal expense;
        private BigDecimal balance;
    }
}
