package com.churchmanager.dto.ministry;

import lombok.*;

import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AddMemberToMinistryDTO {

    /** Função/posição do membro (ex.: Vocal, Guitarra, Mídia, Intercessor) */
    private String rolePosition;

    /** Data de entrada no departamento (opcional, padrão: hoje) */
    private LocalDate joinedAt;
}
