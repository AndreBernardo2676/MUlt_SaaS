package com.churchmanager.dto.member;

import lombok.*;

import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MemberFilterDTO {

    private String search;         // busca por nome, email, telefone
    private String memberType;     // visitor, congregant, member
    private String status;         // active, inactive
    private String maritalStatus;  // single, married, divorced, widowed
    private UUID smallGroupId;     // filtrar por célula
    private Boolean withoutGroup;  // membros sem célula
    private Integer birthMonth;    // mês de aniversário (1-12)
    private String sortBy;         // campo de ordenação
    private String sortDir;        // asc ou desc
}
