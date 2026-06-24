package com.churchmanager.dto.auth;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RegisterRequest {

    /** Nome do tenant (igreja, clínica, oficina, etc.). */
    private String tenantName;

    /**
     * @deprecated · use {@link #tenantName}. Mantido por retrocompatibilidade.
     */
    @Deprecated
    private String churchName;

    /**
     * Tipo de negócio do novo tenant. Aceita lowercase (clinic, workshop, ...)
     * ou nome do enum (CLINIC). Default: COMMERCIAL.
     */
    private String businessType;

    @NotBlank(message = "Nome completo é obrigatório")
    private String fullName;

    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email deve ser válido")
    private String email;

    @NotBlank(message = "Senha é obrigatória")
    @Size(min = 6, message = "Senha deve ter no mínimo 6 caracteres")
    private String password;

    @NotBlank(message = "Confirmação de senha é obrigatória")
    private String confirmPassword;
}
