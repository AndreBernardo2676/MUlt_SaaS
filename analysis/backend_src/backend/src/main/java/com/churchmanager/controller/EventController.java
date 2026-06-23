package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.event.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.EventService;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Tag(name = "Eventos", description = "Gestão de eventos e cultos da igreja")
public class EventController {

    private final EventService eventService;

    // ==================== 1. LISTAR EVENTOS ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'TREASURER', 'RECEPTION', 'VIEWER')")
    @Operation(summary = "Listar eventos",
               description = "Retorna lista paginada de eventos com filtros por data, tipo, status e busca textual.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ApiResponse<PageResponse<EventListResponseDTO>>> listEvents(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por título, descrição ou localização") @RequestParam(required = false) String search,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Tipo: worship, conference, seminar, meeting, rehearsal, event, other") @RequestParam(required = false) String eventType,
            @Parameter(description = "Status: scheduled, ongoing, completed, cancelled") @RequestParam(required = false) String status,
            @Parameter(description = "Campo de ordenação") @RequestParam(defaultValue = "startDatetime") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        EventFilterDTO filter = EventFilterDTO.builder()
                .search(search)
                .startDate(startDate)
                .endDate(endDate)
                .eventType(eventType)
                .status(status)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<EventListResponseDTO> response =
                eventService.listEvents(filter, userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER EVENTO POR ID ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'TREASURER', 'RECEPTION', 'VIEWER')")
    @Operation(summary = "Obter evento por ID",
               description = "Retorna os detalhes completos de um evento, incluindo o responsável pela criação.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Evento encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Evento não encontrado")
    })
    public ResponseEntity<ApiResponse<EventResponseDTO>> getEvent(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        EventResponseDTO response = eventService.getEvent(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR EVENTO ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Criar novo evento",
               description = "Cadastra um novo evento ou culto. Requer role ADMIN, PASTOR, SECRETARY ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Evento criado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<EventResponseDTO>> createEvent(
            @Valid @RequestBody EventRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        EventResponseDTO response =
                eventService.createEvent(request, userDetails.getChurchId(), userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Evento criado com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR EVENTO ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Atualizar evento",
               description = "Atualiza os dados de um evento existente. Requer role ADMIN, PASTOR, SECRETARY ou LEADER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Evento atualizado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Evento não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<EventResponseDTO>> updateEvent(
            @PathVariable UUID id,
            @Valid @RequestBody EventRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        EventResponseDTO response = eventService.updateEvent(id, request, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Evento atualizado com sucesso!", response));
    }

    // ==================== 5. DELETAR EVENTO ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR')")
    @Operation(summary = "Deletar evento",
               description = "Remove permanentemente um evento. Requer role ADMIN ou PASTOR.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Evento removido com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Evento não encontrado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<Void>> deleteEvent(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        eventService.deleteEvent(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Evento removido com sucesso!", null));
    }

    // ==================== 6. EVENTOS PRÓXIMOS ====================

    @GetMapping("/upcoming")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'TREASURER', 'RECEPTION', 'VIEWER')")
    @Operation(summary = "Eventos próximos",
               description = "Retorna lista paginada de eventos futuros (não cancelados), ordenados por data de início crescente.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    public ResponseEntity<ApiResponse<PageResponse<EventListResponseDTO>>> getUpcoming(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<EventListResponseDTO> response =
                eventService.listUpcoming(userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 7. EVENTOS PASSADOS ====================

    @GetMapping("/past")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'TREASURER', 'RECEPTION', 'VIEWER')")
    @Operation(summary = "Eventos passados",
               description = "Retorna lista paginada de eventos já encerrados, ordenados por data de início decrescente.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    public ResponseEntity<ApiResponse<PageResponse<EventListResponseDTO>>> getPast(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<EventListResponseDTO> response =
                eventService.listPast(userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 8. ESTATÍSTICAS ====================

    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER', 'TREASURER', 'RECEPTION', 'VIEWER')")
    @Operation(summary = "Estatísticas de eventos",
               description = "Retorna total de eventos, eventos futuros/passados/cancelados, distribuição por tipo e evolução mensal (últimos 6 meses).")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Estatísticas retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<EventStatisticsDTO>> getStatistics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        EventStatisticsDTO response = eventService.getStatistics(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
