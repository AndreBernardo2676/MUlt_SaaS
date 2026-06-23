package com.churchmanager.dto.user;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserResponse {
    private UUID id;
    private String fullName;
    private String email;
    private String phone;
    private String avatarUrl;
    private String role;
    private Boolean isActive;
    private UUID churchId;
    private String churchName;
    private String churchPlan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
