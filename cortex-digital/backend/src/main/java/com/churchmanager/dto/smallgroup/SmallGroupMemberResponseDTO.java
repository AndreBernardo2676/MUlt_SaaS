package com.churchmanager.dto.smallgroup;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroupMemberResponseDTO {

    private UUID id;          // ID do vínculo (small_group_member)
    private UUID memberId;    // ID do membro
    private String memberName;
    private LocalDate joinedAt;
    private Boolean isActive;
}
