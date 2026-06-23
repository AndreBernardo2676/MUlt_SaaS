package com.churchmanager.dto.financial;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialSummaryDTO {

    private LocalDate startDate;
    private LocalDate endDate;

    private BigDecimal totalIncome;     // total de receitas
    private BigDecimal totalExpense;    // total de despesas
    private BigDecimal balance;         // saldo (receitas - despesas)

    private long incomeCount;           // quantidade de receitas
    private long expenseCount;          // quantidade de despesas
    private long totalCount;            // total de transações
}
