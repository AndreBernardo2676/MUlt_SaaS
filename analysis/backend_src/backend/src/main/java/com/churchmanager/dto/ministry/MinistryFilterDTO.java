package com.churchmanager.dto.ministry;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MinistryFilterDTO {

    private String search;
    private Boolean isActive;
    private String sortBy;
    private String sortDir;
}
