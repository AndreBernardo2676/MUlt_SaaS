package com.churchmanager.dto.smallgroup;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupFilterDTO {

    private String search;        // busca por nome ou descrição
    private String status;        // active, inactive, paused
    private String meetingDay;    // dia de reunião
    private Boolean withoutLeader; // somente grupos sem líder
    private String sortBy;        // campo de ordenação
    private String sortDir;       // asc ou desc
}
