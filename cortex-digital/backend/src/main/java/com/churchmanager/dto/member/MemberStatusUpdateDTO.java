package com.churchmanager.dto.member;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MemberStatusUpdateDTO {

    @NotBlank(message = "Status é obrigatório")
    private String status;
}
