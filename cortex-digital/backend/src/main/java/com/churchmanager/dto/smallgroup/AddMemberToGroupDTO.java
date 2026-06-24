package com.churchmanager.dto.smallgroup;

import lombok.*;

import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AddMemberToGroupDTO {

    /** Data de entrada no grupo (opcional, padrão: hoje). Formato "yyyy-MM-dd". */
    private LocalDate joinedAt;
}
