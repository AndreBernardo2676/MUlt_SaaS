package com.churchmanager.dto.financial;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialTransactionResponseDTO {

    private UUID id;
    private String type;
    private BigDecimal amount;
    private String description;
    private String paymentMethod;
    private LocalDate referenceDate;
    private String notes;
    private String attachmentUrl;

    private UUID tenantId;

    // Categoria completa
    private FinancialCategoryResponseDTO category;

    // Membro relacionado (opcional)
    private UUID memberId;
    private String memberName;

    // Usuário que criou
    private UUID createdById;
    private String createdByName;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
