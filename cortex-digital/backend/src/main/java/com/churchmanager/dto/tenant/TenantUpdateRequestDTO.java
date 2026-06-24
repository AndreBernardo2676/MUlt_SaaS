package com.churchmanager.dto.tenant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Request para o ADMIN atualizar os dados do próprio tenant.
 * BusinessType e slug NÃO podem ser alterados via este endpoint (mudança disruptiva).
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TenantUpdateRequestDTO {

    @Size(max = 255)
    private String name;

    @Size(max = 500)
    private String logoUrl;

    @Size(max = 255)
    private String address;

    @Size(max = 100)
    private String city;

    @Size(max = 50)
    private String state;

    @Size(max = 30)
    private String phone;

    @Email
    @Size(max = 255)
    private String email;

    @Size(max = 255)
    private String website;
}
