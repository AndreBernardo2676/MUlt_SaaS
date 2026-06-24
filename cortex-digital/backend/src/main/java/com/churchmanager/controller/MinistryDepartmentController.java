package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.MinistryDepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ministries")
@RequiredArgsConstructor
@Tag(name = "Ministérios / Departamentos", description = "Gestão de departamentos ministeriais da igreja")
public class MinistryDepartmentController {

    private final MinistryDepartmentService departmentService;

    // ==================== 1. LISTAR DEPARTAMENTOS ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Listar departamentos",
               description = "Retorna lista paginada de departamentos ministeriais com filtros por status ativo, busca por nome ou descrição.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ApiResponse<PageResponse<MinistryDepartmentListResponseDTO>>> listDepartments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por nome ou descrição") @RequestParam(required = false) String search,
            @Parameter(description = "Filtrar por ativo/inativo") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "Campo de ordenação: name, createdAt, isActive") @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        MinistryFilterDTO filter = MinistryFilterDTO.builder()
                .search(search)
                .isActive(isActive)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<MinistryDepartmentListResponseDTO> response =
                departmentService.listDepartments(filter, userDetails.getTenantId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER DEPARTAMENTO ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Obter departamento por ID",
               description = "Retorna os detalhes completos de um departamento, incluindo líder e total de membros.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Departamento encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado")
    })
    public ResponseEntity<ApiResponse<MinistryDepartmentResponseDTO>> getDepartment(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryDepartmentResponseDTO response = departmentService.getDepartment(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR DEPARTAMENTO ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Criar departamento",
               description = "Cadastra um novo departamento ministerial. O nome deve ser único na igreja. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Departamento criado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos ou nome duplicado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<MinistryDepartmentResponseDTO>> createDepartment(
            @Valid @RequestBody MinistryDepartmentRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryDepartmentResponseDTO response = departmentService.createDepartment(request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Departamento criado com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR DEPARTAMENTO ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Atualizar departamento",
               description = "Atualiza os dados de um departamento existente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Departamento atualizado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<MinistryDepartmentResponseDTO>> updateDepartment(
            @PathVariable UUID id,
            @Valid @RequestBody MinistryDepartmentRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryDepartmentResponseDTO response = departmentService.updateDepartment(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Departamento atualizado com sucesso!", response));
    }

    // ==================== 5. DELETAR DEPARTAMENTO ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Deletar departamento",
               description = "Remove permanentemente um departamento e seus vínculos de membros. Requer role ADMIN ou PASTOR.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Departamento removido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        departmentService.deleteDepartment(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Departamento removido com sucesso!", null));
    }

    // ==================== 6. LISTAR MEMBROS DO DEPARTAMENTO ====================

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Listar membros do departamento",
               description = "Retorna a lista de membros vinculados a um departamento, incluindo função/posição, ordenada por nome.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado")
    })
    public ResponseEntity<ApiResponse<List<MinistryDepartmentMemberResponseDTO>>> listMembers(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<MinistryDepartmentMemberResponseDTO> response =
                departmentService.listMembers(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 7. ADICIONAR MEMBRO AO DEPARTAMENTO ====================

    @PostMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Adicionar membro ao departamento",
               description = "Vincula um membro ao departamento com função/posição opcional. Não permite duplicatas. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Membro adicionado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro já está no departamento ou inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado")
    })
    public ResponseEntity<ApiResponse<MinistryDepartmentMemberResponseDTO>> addMember(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @RequestBody(required = false) AddMemberToMinistryDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryDepartmentMemberResponseDTO response =
                departmentService.addMember(id, memberId, request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Membro adicionado ao departamento com sucesso!", response));
    }

    // ==================== 8. REMOVER MEMBRO DO DEPARTAMENTO ====================

    @DeleteMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Remover membro do departamento",
               description = "Remove o vínculo de um membro com o departamento. Se for o líder, a liderança é removida automaticamente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro removido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro não está no departamento"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado")
    })
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        departmentService.removeMember(id, memberId, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Membro removido do departamento com sucesso!", null));
    }

    // ==================== 9. DEFINIR LÍDER ====================

    @PutMapping("/{id}/leader")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Definir líder do departamento",
               description = "Define o líder do departamento. O líder deve ser um membro válido da igreja; se não pertencer ao departamento, será adicionado automaticamente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Líder definido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Líder inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departamento não encontrado")
    })
    public ResponseEntity<ApiResponse<MinistryDepartmentResponseDTO>> setLeader(
            @PathVariable UUID id,
            @Valid @RequestBody SetMinistryLeaderDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryDepartmentResponseDTO response = departmentService.setLeader(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Líder do departamento definido com sucesso!", response));
    }

    // ==================== 10. ESTATÍSTICAS ====================

    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Estatísticas de ministérios",
               description = "Retorna total de departamentos, ativos, membros em departamentos, média por departamento, sem líder, total de escalas, escalas futuras e distribuição por departamento.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Estatísticas retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<MinistryStatisticsDTO>> getStatistics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryStatisticsDTO response = departmentService.getStatistics(userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
