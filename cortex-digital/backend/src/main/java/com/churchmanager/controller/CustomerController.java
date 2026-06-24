package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.member.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * CustomerController · endpoint canônico da plataforma Cortex Digital.
 *
 * Endpoint `/api/customers` representa o conceito reaproveitado de Member
 * adaptado para múltiplos nichos via {@code customData} (JSONB).
 *
 * Mantém o legado {@link MemberController} em `/api/members` para retrocompatibilidade
 * durante a migração SaaS Multi-Tenant. Ambos compartilham o mesmo {@link MemberService}.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Gestão de clientes (multi-nicho · com customData JSONB)")
public class CustomerController {

    private final MemberService memberService;

    @GetMapping
    @Operation(summary = "Listar clientes",
               description = "Lista paginada de clientes do tenant atual com filtros.")
    public ResponseEntity<ApiResponse<PageResponse<MemberListResponseDTO>>> listCustomers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por nome, email ou telefone") @RequestParam(required = false) String search,
            @Parameter(description = "Tipo: visitor, congregant, member (legacy)") @RequestParam(required = false) String memberType,
            @Parameter(description = "Status: active, inactive") @RequestParam(required = false) String status,
            @Parameter(description = "Estado civil (legacy)") @RequestParam(required = false) String maritalStatus,
            @Parameter(description = "Mês de aniversário (1-12)") @RequestParam(required = false) Integer birthMonth,
            @Parameter(description = "Campo de ordenação") @RequestParam(defaultValue = "fullName") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        MemberFilterDTO filter = MemberFilterDTO.builder()
                .search(search)
                .memberType(memberType)
                .status(status)
                .maritalStatus(maritalStatus)
                .birthMonth(birthMonth)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<MemberListResponseDTO> response = memberService.listMembers(filter, userDetails.getTenantId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obter cliente por ID")
    public ResponseEntity<ApiResponse<MemberResponseDTO>> getCustomer(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok(memberService.getMember(id, userDetails.getTenantId())));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'RECEPTION')")
    @Operation(summary = "Criar novo cliente")
    public ResponseEntity<ApiResponse<MemberResponseDTO>> createCustomer(
            @Valid @RequestBody MemberRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.createMember(request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cliente criado com sucesso!", response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Atualizar cliente")
    public ResponseEntity<ApiResponse<MemberResponseDTO>> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody MemberRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.updateMember(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Cliente atualizado com sucesso!", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Desativar cliente (soft delete)")
    public ResponseEntity<ApiResponse<Void>> deleteCustomer(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        memberService.deleteMember(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Cliente desativado com sucesso!", null));
    }

    @GetMapping("/statistics")
    @Operation(summary = "Estatísticas dos clientes")
    public ResponseEntity<ApiResponse<MemberStatisticsDTO>> getStatistics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok(memberService.getStatistics(userDetails.getTenantId())));
    }

    @GetMapping("/birthdays")
    @Operation(summary = "Aniversariantes do mês")
    public ResponseEntity<ApiResponse<List<MemberListResponseDTO>>> getBirthdays(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Integer month) {
        int targetMonth = (month != null) ? month : LocalDate.now().getMonthValue();
        return ResponseEntity.ok(ApiResponse.ok(memberService.getBirthdays(userDetails.getTenantId(), targetMonth)));
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'RECEPTION')")
    @Operation(summary = "Upload de foto do cliente")
    public ResponseEntity<ApiResponse<MemberResponseDTO>> uploadPhoto(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok("Foto atualizada com sucesso!",
                memberService.uploadPhoto(id, userDetails.getTenantId(), file)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Atualizar status do cliente")
    public ResponseEntity<ApiResponse<MemberResponseDTO>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody MemberStatusUpdateDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok("Status atualizado com sucesso!",
                memberService.updateStatus(id, userDetails.getTenantId(), request)));
    }
}
