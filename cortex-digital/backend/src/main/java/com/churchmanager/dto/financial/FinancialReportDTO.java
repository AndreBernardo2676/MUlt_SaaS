package com.churchmanager.dto.financial;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialReportDTO {

    private LocalDate startDate;
    private LocalDate endDate;
    private String generatedAt;

    // Resumo geral
    private FinancialSummaryDTO summary;

    // Transações detalhadas do período
    private List<FinancialTransactionResponseDTO> transactions;

    // Agrupamentos
    private List<GroupedAmount> byCategory;
    private List<GroupedAmount> byType;
    private List<GroupedAmount> byPaymentMethod;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class GroupedAmount {
        private String label;
        private String type;        // income/expense quando aplicável
        private BigDecimal amount;
        private long count;
    }
}
