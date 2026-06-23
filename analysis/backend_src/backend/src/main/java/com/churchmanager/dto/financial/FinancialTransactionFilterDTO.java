package com.churchmanager.dto.financial;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialTransactionFilterDTO {

    private String search;          // busca por descrição/observações
    private LocalDate startDate;    // data inicial (referenceDate >=)
    private LocalDate endDate;      // data final (referenceDate <=)
    private String type;            // income, expense
    private UUID categoryId;        // filtrar por categoria
    private String paymentMethod;   // cash, debit, credit, pix, transfer, check
    private UUID memberId;          // filtrar por membro
    private String sortBy;          // campo de ordenação
    private String sortDir;         // asc ou desc
}
