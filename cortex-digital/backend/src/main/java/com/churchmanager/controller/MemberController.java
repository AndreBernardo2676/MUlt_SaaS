package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.member.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@Tag(name = "Membros", description = "Gestão completa de membros da igreja")
public class MemberController {

    private final MemberService memberService;

    // ==================== 1. LISTAR MEMBROS (com filtros e paginação) ====================

    @GetMapping
    @Operation(summary = "Listar membros",
               description = "Retorna lista paginada de membros com filtros por tipo, status, estado civil, busca textual, etc.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ApiResponse<PageResponse<MemberListResponseDTO>>> listMembers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por nome, email ou telefone") @RequestParam(required = false) String search,
            @Parameter(description = "Tipo: visitor, congregant, member") @RequestParam(required = false) String memberType,
            @Parameter(description = "Status: active, inactive") @RequestParam(required = false) String status,
            @Parameter(description = "Estado civil: single, married, divorced, widowed") @RequestParam(required = false) String maritalStatus,
            @Parameter(description = "ID do pequeno grupo") @RequestParam(required = false) UUID smallGroupId,
            @Parameter(description = "Apenas membros sem grupo") @RequestParam(required = false) Boolean withoutGroup,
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
                .smallGroupId(smallGroupId)
                .withoutGroup(withoutGroup)
                .birthMonth(birthMonth)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<MemberListResponseDTO> response = memberService.listMembers(filter, userDetails.getTenantId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER MEMBRO POR ID ====================

    @GetMapping("/{id}")
    @Operation(summary = "Obter membro por ID",
               description = "Retorna os detalhes completos de um membro, incluindo grupos e idade calculada.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado")
    })
    public ResponseEntity<ApiResponse<MemberResponseDTO>> getMember(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.getMember(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR MEMBRO ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'RECEPTION')")
    @Operation(summary = "Criar novo membro",
               description = "Cadastra um novo membro na igreja. Requer role ADMIN, PASTOR, SECRETARY, LEADER ou RECEPTION.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Membro criado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos ou membro duplicado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<MemberResponseDTO>> createMember(
            @Valid @RequestBody MemberRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.createMember(request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Membro criado com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR MEMBRO ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Atualizar membro",
               description = "Atualiza os dados de um membro existente. Requer role ADMIN, PASTOR, SECRETARY ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro atualizado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<MemberResponseDTO>> updateMember(
            @PathVariable UUID id,
            @Valid @RequestBody MemberRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.updateMember(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Membro atualizado com sucesso!", response));
    }

    // ==================== 5. DELETAR MEMBRO (soft delete) ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Desativar membro",
               description = "Realiza soft delete (desativação) do membro. Requer role ADMIN, PASTOR ou SECRETARY.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro desativado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<Void>> deleteMember(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        memberService.deleteMember(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Membro desativado com sucesso!", null));
    }

    // ==================== 6. ESTATÍSTICAS ====================

    @GetMapping("/statistics")
    @Operation(summary = "Obter estatísticas dos membros",
               description = "Retorna estatísticas gerais: total, ativos, inativos, por tipo, por estado civil, aniversariantes, etc.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Estatísticas retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<MemberStatisticsDTO>> getStatistics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberStatisticsDTO response = memberService.getStatistics(userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 7. ANIVERSARIANTES ====================

    @GetMapping("/birthdays")
    @Operation(summary = "Listar aniversariantes do mês",
               description = "Retorna os membros ativos que fazem aniversário no mês informado. Se não informado, usa o mês atual.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista de aniversariantes retornada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Mês inválido")
    })
    public ResponseEntity<ApiResponse<List<MemberListResponseDTO>>> getBirthdays(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Mês (1-12). Padrão: mês atual") @RequestParam(required = false) Integer month) {
        int targetMonth = (month != null) ? month : LocalDate.now().getMonthValue();
        List<MemberListResponseDTO> response = memberService.getBirthdays(userDetails.getTenantId(), targetMonth);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 8. UPLOAD DE FOTO ====================

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'RECEPTION')")
    @Operation(summary = "Upload de foto do membro",
               description = "Faz upload da foto do membro. Aceita JPG, PNG, GIF e WEBP. Tamanho máximo: 5MB.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Foto atualizada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Arquivo inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado")
    })
    public ResponseEntity<ApiResponse<MemberResponseDTO>> uploadPhoto(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.uploadPhoto(id, userDetails.getTenantId(), file);
        return ResponseEntity.ok(ApiResponse.ok("Foto atualizada com sucesso!", response));
    }

    // ==================== 9. ATUALIZAR STATUS ====================

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Atualizar status do membro",
               description = "Altera o status do membro (ativar/desativar). Requer role ADMIN, PASTOR ou SECRETARY.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Status inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado")
    })
    public ResponseEntity<ApiResponse<MemberResponseDTO>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody MemberStatusUpdateDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MemberResponseDTO response = memberService.updateStatus(id, userDetails.getTenantId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Status atualizado com sucesso!", response));
    }
}
