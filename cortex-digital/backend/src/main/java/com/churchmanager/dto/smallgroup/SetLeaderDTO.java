package com.churchmanager.dto.smallgroup;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SetLeaderDTO {

    @NotNull(message = "O ID do membro líder é obrigatório")
    private UUID memberId;
}
