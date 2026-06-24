package com.churchmanager.dto.financial;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FinancialCategoryResponseDTO {

    private UUID id;
    private String name;
    private String type;
    private String color;
    private String icon;
    private Boolean isActive;
    private UUID tenantId;
    private long transactionCount;
    private LocalDateTime createdAt;
}
