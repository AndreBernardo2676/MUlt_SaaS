package com.churchmanager.dto.ministry;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryDepartmentRequestDTO {

    @NotBlank(message = "O nome do departamento é obrigatório")
    @Size(max = 150, message = "O nome do departamento deve ter no máximo 150 caracteres")
    private String name;

    private String description;
    private UUID leaderId;
    private String color;
    private String icon;
    private Boolean isActive;
}
