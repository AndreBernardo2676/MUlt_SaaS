package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.tenant.TenantResponseDTO;
import com.churchmanager.dto.tenant.TenantUpdateRequestDTO;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
@Tag(name = "Tenants", description = "Gestão do tenant (SaaS Multi-Tenant)")
public class TenantController {

    private final TenantService tenantService;

    @GetMapping("/me")
    @Operation(summary = "Obter dados do tenant do usuário autenticado")
    public ResponseEntity<ApiResponse<TenantResponseDTO>> getMyTenant(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        TenantResponseDTO response = tenantService.getCurrentTenant(userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar dados do tenant",
               description = "Permite ao ADMIN atualizar dados do próprio tenant. " +
                             "BusinessType e slug não podem ser alterados via este endpoint.")
    public ResponseEntity<ApiResponse<TenantResponseDTO>> updateMyTenant(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody TenantUpdateRequestDTO request) {
        TenantResponseDTO response = tenantService.updateCurrentTenant(userDetails.getTenantId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Tenant atualizado com sucesso!", response));
    }
}
