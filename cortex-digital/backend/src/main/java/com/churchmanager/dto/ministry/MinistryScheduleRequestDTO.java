package com.churchmanager.dto.ministry;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryScheduleRequestDTO {

    @NotNull(message = "O ID do departamento é obrigatório")
    private UUID departmentId;

    /** ID do evento associado (opcional) */
    private UUID eventId;

    @NotNull(message = "O ID do membro é obrigatório")
    private UUID memberId;

    /** Função/posição na escala (ex.: Vocal, Guitarra, Bateria, Mídia, Som) */
    private String role;

    @NotNull(message = "A data da escala é obrigatória")
    private LocalDate scheduledDate;

    /** Status: scheduled, confirmed, absent, replaced */
    private String status;

    private String notes;
}
