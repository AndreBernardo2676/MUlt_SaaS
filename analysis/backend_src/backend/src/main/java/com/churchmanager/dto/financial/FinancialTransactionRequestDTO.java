package com.churchmanager.dto.financial;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialTransactionRequestDTO {

    @NotNull(message = "Tipo da transação é obrigatório (income ou expense)")
    private String type; // income, expense

    @NotNull(message = "Valor é obrigatório")
    @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Valor inválido (máximo 10 dígitos inteiros e 2 decimais)")
    private BigDecimal amount;

    @NotBlank(message = "Descrição é obrigatória")
    @Size(min = 2, max = 300, message = "Descrição deve ter entre 2 e 300 caracteres")
    private String description;

    @NotNull(message = "Método de pagamento é obrigatório")
    private String paymentMethod; // cash, debit, credit, pix, transfer, check

    @NotNull(message = "Data de referência é obrigatória")
    private LocalDate referenceDate;

    private UUID categoryId;

    private UUID memberId;

    @Size(max = 1000, message = "Observações devem ter no máximo 1000 caracteres")
    private String notes;
}
