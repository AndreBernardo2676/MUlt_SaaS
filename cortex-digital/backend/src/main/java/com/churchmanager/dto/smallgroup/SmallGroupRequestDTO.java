package com.churchmanager.dto.smallgroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupRequestDTO {

    @NotBlank(message = "O nome do grupo é obrigatório")
    @Size(max = 150, message = "O nome do grupo deve ter no máximo 150 caracteres")
    private String name;

    private String description;

    /** ID do membro líder (opcional). Deve ser um membro da mesma igreja. */
    private UUID leaderId;

    /** ID do membro co-líder (opcional). Deve ser um membro da mesma igreja. */
    private UUID coLeaderId;

    /** Dia de reunião: monday, tuesday, ... sunday (livre). */
    private String meetingDay;

    /** Horário de reunião no formato "HH:mm" (ex.: "19:30"). */
    private String meetingTime;

    private String address;
    private String city;
    private String neighborhood;

    /** Capacidade máxima de membros (padrão 15). */
    private Integer capacity;

    /** Status do grupo: active, inactive, paused. */
    private String status;
}
