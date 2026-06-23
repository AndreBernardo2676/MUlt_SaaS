package com.churchmanager.dto.auth;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProfileUpdateRequest {
    private String fullName;
    private String phone;
    private String avatarUrl;
}
