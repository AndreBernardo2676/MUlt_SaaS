package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.user.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Gestão de usuários da igreja")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Listar usuários da igreja", description = "Retorna lista paginada de usuários da igreja do usuário autenticado.")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listUsers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<UserResponse> response = userService.listUsers(userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obter usuário por ID")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        UserResponse response = userService.getUser(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Atualizar usuário", description = "Apenas ADMIN e PASTOR podem atualizar outros usuários.")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UserUpdateRequest request) {
        UserResponse response = userService.updateUser(id, userDetails.getChurchId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Usuário atualizado com sucesso!", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Desativar usuário", description = "Desativa o usuário (soft delete). Apenas ADMIN e PASTOR.")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        userService.deleteUser(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Usuário desativado com sucesso!", null));
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Alterar role do usuário",
               description = "Altera o nível de acesso do usuário. Apenas ADMIN e PASTOR. " +
                             "Roles: admin, pastor, treasurer, secretary, leader, reception, viewer")
    public ResponseEntity<ApiResponse<UserResponse>> updateRole(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody RoleUpdateRequest request) {
        UserResponse response = userService.updateUserRole(id, userDetails.getChurchId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Role atualizado com sucesso!", response));
    }
}
