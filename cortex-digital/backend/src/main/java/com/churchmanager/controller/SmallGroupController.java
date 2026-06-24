package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.smallgroup.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.SmallGroupService;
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
@RequestMapping("/api/small-groups")
@RequiredArgsConstructor
@Tag(name = "Grupos Pequenos / Células", description = "Gestão de células e grupos pequenos da igreja")
public class SmallGroupController {

    private final SmallGroupService smallGroupService;

    // ==================== 1. LISTAR GRUPOS ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Listar grupos pequenos",
               description = "Retorna lista paginada de grupos/células com filtros por status, dia de reunião, sem líder e busca textual por nome ou descrição.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ApiResponse<PageResponse<SmallGroupListResponseDTO>>> listGroups(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por nome ou descrição") @RequestParam(required = false) String search,
            @Parameter(description = "Status: active, inactive, paused") @RequestParam(required = false) String status,
            @Parameter(description = "Dia de reunião (ex.: monday)") @RequestParam(required = false) String meetingDay,
            @Parameter(description = "Somente grupos sem líder") @RequestParam(required = false) Boolean withoutLeader,
            @Parameter(description = "Campo de ordenação: name, status, meetingDay, capacity, createdAt") @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        SmallGroupFilterDTO filter = SmallGroupFilterDTO.builder()
                .search(search)
                .status(status)
                .meetingDay(meetingDay)
                .withoutLeader(withoutLeader)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<SmallGroupListResponseDTO> response =
                smallGroupService.listGroups(filter, userDetails.getTenantId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER GRUPO POR ID ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Obter grupo por ID",
               description = "Retorna os detalhes completos de um grupo, incluindo líder, co-líder e total de membros.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Grupo encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado")
    })
    public ResponseEntity<ApiResponse<SmallGroupResponseDTO>> getGroup(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupResponseDTO response = smallGroupService.getGroup(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR GRUPO ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Criar novo grupo",
               description = "Cadastra um novo grupo/célula. O nome deve ser único na igreja. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Grupo criado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos ou nome duplicado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<SmallGroupResponseDTO>> createGroup(
            @Valid @RequestBody SmallGroupRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupResponseDTO response = smallGroupService.createGroup(request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Grupo criado com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR GRUPO ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Atualizar grupo",
               description = "Atualiza os dados de um grupo existente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Grupo atualizado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<SmallGroupResponseDTO>> updateGroup(
            @PathVariable UUID id,
            @Valid @RequestBody SmallGroupRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupResponseDTO response = smallGroupService.updateGroup(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Grupo atualizado com sucesso!", response));
    }

    // ==================== 5. DELETAR GRUPO ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Deletar grupo",
               description = "Remove permanentemente um grupo e todos os seus vínculos de membros. Requer role ADMIN ou PASTOR.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Grupo removido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<Void>> deleteGroup(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        smallGroupService.deleteGroup(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Grupo removido com sucesso!", null));
    }

    // ==================== 6. LISTAR MEMBROS DO GRUPO ====================

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Listar membros do grupo",
               description = "Retorna a lista de membros vinculados a um grupo, ordenada por nome.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado")
    })
    public ResponseEntity<ApiResponse<List<SmallGroupMemberResponseDTO>>> listMembers(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<SmallGroupMemberResponseDTO> response = smallGroupService.listMembers(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 7. ADICIONAR MEMBRO AO GRUPO ====================

    @PostMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Adicionar membro ao grupo",
               description = "Vincula um membro da igreja a um grupo. Não permite membros duplicados no mesmo grupo. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Membro adicionado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro já está no grupo ou inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado")
    })
    public ResponseEntity<ApiResponse<SmallGroupMemberResponseDTO>> addMember(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @RequestBody(required = false) AddMemberToGroupDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupMemberResponseDTO response =
                smallGroupService.addMember(id, memberId, request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Membro adicionado ao grupo com sucesso!", response));
    }

    // ==================== 8. REMOVER MEMBRO DO GRUPO ====================

    @DeleteMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Remover membro do grupo",
               description = "Remove o vínculo de um membro com o grupo. Se o membro for o líder, a liderança do grupo é removida automaticamente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro removido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro não está no grupo"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado")
    })
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        smallGroupService.removeMember(id, memberId, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Membro removido do grupo com sucesso!", null));
    }

    // ==================== 9. DEFINIR / ALTERAR LÍDER ====================

    @PutMapping("/{id}/leader")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Definir ou alterar líder do grupo",
               description = "Define o líder do grupo. O líder deve ser um membro válido da igreja; se ainda não pertencer ao grupo, será adicionado automaticamente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Líder definido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Líder inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Grupo não encontrado")
    })
    public ResponseEntity<ApiResponse<SmallGroupResponseDTO>> setLeader(
            @PathVariable UUID id,
            @Valid @RequestBody SetLeaderDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupResponseDTO response = smallGroupService.setLeader(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Líder do grupo definido com sucesso!", response));
    }

    // ==================== 10. ESTATÍSTICAS ====================

    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Estatísticas de grupos",
               description = "Retorna total de grupos, grupos ativos, total de membros em grupos, média de membros por grupo, grupos sem líder e distribuição por status.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Estatísticas retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<SmallGroupStatisticsDTO>> getStatistics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupStatisticsDTO response = smallGroupService.getStatistics(userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 11. GRUPOS SEM LÍDER ====================

    @GetMapping("/without-leader")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Grupos sem líder",
               description = "Retorna a lista de grupos que ainda não possuem líder definido, ordenada por nome.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    public ResponseEntity<ApiResponse<List<SmallGroupListResponseDTO>>> getWithoutLeader(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<SmallGroupListResponseDTO> response =
                smallGroupService.listGroupsWithoutLeader(userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
