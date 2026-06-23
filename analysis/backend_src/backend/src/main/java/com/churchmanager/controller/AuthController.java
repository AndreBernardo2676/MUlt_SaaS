package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.auth.*;
import com.churchmanager.dto.user.UserResponse;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Endpoints de autenticação e registro")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Registrar nova igreja e usuário administrador",
               description = "Cria uma nova igreja e o primeiro usuário com role ADMIN. Retorna tokens JWT.")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Igreja e usuário registrados com sucesso!", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Login com email e senha",
               description = "Autentica o usuário e retorna tokens JWT (access + refresh).")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Login realizado com sucesso!", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar token de acesso",
               description = "Gera um novo access token usando o refresh token.")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.ok("Token renovado com sucesso!", response));
    }

    @GetMapping("/me")
    @Operation(summary = "Obter perfil do usuário autenticado",
               description = "Retorna os dados do perfil e da igreja do usuário autenticado.")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal CustomUserDetails userDetails) {
        UserResponse response = authService.getCurrentUser(userDetails.getId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/profile")
    @Operation(summary = "Atualizar perfil do usuário autenticado",
               description = "Permite ao usuário atualizar seu nome, telefone e avatar.")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ProfileUpdateRequest request) {
        UserResponse response = authService.updateProfile(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Perfil atualizado com sucesso!", response));
    }
}
