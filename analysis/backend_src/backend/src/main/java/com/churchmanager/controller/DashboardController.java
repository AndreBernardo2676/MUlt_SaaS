package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.dashboard.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Painel gerencial consolidado com KPIs, métricas de crescimento e relatórios executivos da igreja")
public class DashboardController {

    private final DashboardService dashboardService;

    // ==================== 1. VISÃO GERAL ====================

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'TREASURER')")
    @Operation(summary = "Visão geral consolidada",
               description = "Retorna todos os KPIs principais em uma única chamada: membros, financeiro, eventos, células e ministérios.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard retornado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<DashboardOverviewDTO>> getOverview(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        DashboardOverviewDTO response = dashboardService.getOverview(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. MÉTRICAS DE CRESCIMENTO ====================

    @GetMapping("/growth")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'TREASURER')")
    @Operation(summary = "Métricas de crescimento",
               description = "Retorna métricas de crescimento mensal de membros e finanças, com evolução dos últimos 12 meses para gráficos.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Métricas retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<GrowthMetricsDTO>> getGrowthMetrics(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        GrowthMetricsDTO response = dashboardService.getGrowthMetrics(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. RESUMO DE MEMBROS ====================

    @GetMapping("/members-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Resumo de membros",
               description = "Retorna resumo de membros com total, ativos, inativos, novos no mês, aniversariantes, sem grupo, batizados e distribuição por tipo/estado civil.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<MembersSummaryDTO>> getMembersSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MembersSummaryDTO response = dashboardService.getMembersSummary(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 4. RESUMO FINANCEIRO ====================

    @GetMapping("/financial-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Resumo financeiro",
               description = "Retorna resumo financeiro com receitas, despesas e saldo do mês atual, mês anterior e ano corrente, incluindo top categorias e taxa de crescimento.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<FinancialSummaryDTO>> getFinancialSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialSummaryDTO response = dashboardService.getFinancialSummary(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 5. RESUMO DE EVENTOS ====================

    @GetMapping("/events-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY')")
    @Operation(summary = "Resumo de eventos",
               description = "Retorna resumo de eventos com total, próximos, passados, cancelados, eventos do mês e lista dos próximos 7 dias.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<EventsSummaryDTO>> getEventsSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        EventsSummaryDTO response = dashboardService.getEventsSummary(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 6. RESUMO DE MINISTÉRIOS ====================

    @GetMapping("/ministries-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Resumo de ministérios",
               description = "Retorna resumo de departamentos ministeriais com total, ativos, membros, escalas próximas e detalhes por departamento.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<MinistriesSummaryDTO>> getMinistriesSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MinistriesSummaryDTO response = dashboardService.getMinistriesSummary(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 7. RESUMO DE CÉLULAS ====================

    @GetMapping("/small-groups-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'LEADER')")
    @Operation(summary = "Resumo de células / grupos pequenos",
               description = "Retorna resumo de grupos pequenos com total, ativos, membros, sem líder, média por grupo e distribuição por status.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<SmallGroupsSummaryDTO>> getSmallGroupsSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SmallGroupsSummaryDTO response = dashboardService.getSmallGroupsSummary(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 8. ATIVIDADES RECENTES ====================

    @GetMapping("/activities")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'SECRETARY', 'TREASURER')")
    @Operation(summary = "Atividades recentes",
               description = "Retorna as atividades mais recentes do sistema: últimos membros cadastrados, últimas transações, próximos eventos e próximas escalas (5 de cada).")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Atividades retornadas com sucesso")
    })
    public ResponseEntity<ApiResponse<RecentActivityDTO>> getRecentActivities(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        RecentActivityDTO response = dashboardService.getRecentActivities(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
