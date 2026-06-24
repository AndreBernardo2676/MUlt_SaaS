package com.churchmanager.dto.tenant;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Resposta com os dados do tenant atual do usuário autenticado.
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TenantResponseDTO {

    private UUID id;
    private String name;
    private String slug;
    private String logoUrl;
    private String address;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String website;
    private String plan;
    private String businessType;  // valor JSON (lowercase) do enum BusinessType
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
