package com.churchmanager.dto.user;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserUpdateRequest {
    private String fullName;
    private String email;
    private String phone;
    private String avatarUrl;
    private Boolean isActive;
}
