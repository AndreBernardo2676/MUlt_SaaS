package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.MinistryScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ministry-schedules")
@RequiredArgsConstructor
@Tag(name = "Escalas de Serviço", description = "Gestão de escalas e atribuições de membros nos ministérios")
public class MinistryScheduleController {

    private final MinistryScheduleService scheduleService;

    // ==================== 1. LISTAR ESCALAS ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Listar escalas",
               description = "Retorna lista paginada de escalas com filtros por departamento, membro, status, período e busca textual.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ApiResponse<PageResponse<MinistryScheduleListResponseDTO>>> listSchedules(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "ID do departamento") @RequestParam(required = false) UUID departmentId,
            @Parameter(description = "ID do membro") @RequestParam(required = false) UUID memberId,
            @Parameter(description = "Status: scheduled, confirmed, absent, replaced") @RequestParam(required = false) String status,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Busca por função ou notas") @RequestParam(required = false) String search,
            @Parameter(description = "Campo de ordenação: scheduledDate, role, status, createdAt") @RequestParam(defaultValue = "scheduledDate") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        MinistryScheduleFilterDTO filter = MinistryScheduleFilterDTO.builder()
                .departmentId(departmentId)
                .memberId(memberId)
                .status(status)
                .startDate(startDate)
                .endDate(endDate)
                .search(search)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<MinistryScheduleListResponseDTO> response =
                scheduleService.listSchedules(filter, userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER ESCALA ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Obter escala por ID",
               description = "Retorna os detalhes completos de uma escala, incluindo departamento, evento e membro.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Escala encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Escala não encontrada")
    })
    public ResponseEntity<ApiResponse<MinistryScheduleResponseDTO>> getSchedule(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryScheduleResponseDTO response = scheduleService.getSchedule(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR ESCALA ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Criar nova escala",
               description = "Cadastra uma nova escala de serviço. O membro deve pertencer ao departamento informado. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Escala criada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<MinistryScheduleResponseDTO>> createSchedule(
            @Valid @RequestBody MinistryScheduleRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryScheduleResponseDTO response = scheduleService.createSchedule(request, userDetails.getChurchId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Escala criada com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR ESCALA ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Atualizar escala",
               description = "Atualiza os dados de uma escala existente. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Escala atualizada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Escala não encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<MinistryScheduleResponseDTO>> updateSchedule(
            @PathVariable UUID id,
            @Valid @RequestBody MinistryScheduleRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryScheduleResponseDTO response = scheduleService.updateSchedule(id, request, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Escala atualizada com sucesso!", response));
    }

    // ==================== 5. DELETAR ESCALA ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Deletar escala",
               description = "Remove permanentemente uma escala de serviço. Requer role ADMIN ou PASTOR.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Escala removida com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Escala não encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<Void>> deleteSchedule(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        scheduleService.deleteSchedule(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Escala removida com sucesso!", null));
    }

    // ==================== 6. ATRIBUIR MEMBRO À ESCALA ====================

    @PostMapping("/{id}/assign/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Atribuir membro à escala",
               description = "Atribui (ou reatribui) um membro a uma escala existente. O membro deve pertencer ao departamento da escala. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro atribuído com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro não pertence ao departamento"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Escala não encontrada")
    })
    public ResponseEntity<ApiResponse<MinistryScheduleResponseDTO>> assignMember(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryScheduleResponseDTO response = scheduleService.assignMember(id, memberId, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Membro atribuído à escala com sucesso!", response));
    }

    // ==================== 7. REMOVER MEMBRO DA ESCALA ====================

    @DeleteMapping("/{id}/remove/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'LEADER')")
    @Operation(summary = "Remover membro da escala",
               description = "Remove um membro de uma escala, alterando o status para 'replaced'. Requer role ADMIN, PASTOR ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Membro removido da escala"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Membro não está atribuído a esta escala"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Escala não encontrada")
    })
    public ResponseEntity<ApiResponse<MinistryScheduleResponseDTO>> removeMemberFromSchedule(
            @PathVariable UUID id,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistryScheduleResponseDTO response = scheduleService.removeMemberFromSchedule(id, memberId, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Membro removido da escala com sucesso!", response));
    }

    // ==================== 8. ESCALAS PRÓXIMAS ====================

    @GetMapping("/upcoming")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Escalas próximas",
               description = "Retorna lista paginada de escalas futuras (a partir de hoje), excluindo ausências, ordenadas por data crescente.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    public ResponseEntity<ApiResponse<PageResponse<MinistryScheduleListResponseDTO>>> getUpcoming(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<MinistryScheduleListResponseDTO> response =
                scheduleService.listUpcoming(userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 9. ESCALAS DE UM MEMBRO ====================

    @GetMapping("/by-member/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Escalas de um membro",
               description = "Retorna lista paginada de todas as escalas de um membro específico, ordenadas por data decrescente.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Membro não encontrado")
    })
    public ResponseEntity<ApiResponse<PageResponse<MinistryScheduleListResponseDTO>>> getByMember(
            @PathVariable UUID memberId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<MinistryScheduleListResponseDTO> response =
                scheduleService.listByMember(memberId, userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 10. ESCALAS POR PERÍODO ====================

    @GetMapping("/by-date")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Escalas por período",
               description = "Retorna todas as escalas em um intervalo de datas. As datas de início e fim são obrigatórias.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Datas inválidas")
    })
    public ResponseEntity<ApiResponse<List<MinistryScheduleResponseDTO>>> getByDateRange(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Data inicial (yyyy-MM-dd)", required = true)
                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)", required = true)
                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<MinistryScheduleResponseDTO> response =
                scheduleService.listByDateRange(userDetails.getChurchId(), startDate, endDate);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
