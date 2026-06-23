package com.churchmanager.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RoleUpdateRequest {
    @NotBlank(message = "Role é obrigatório")
    private String role;
}
