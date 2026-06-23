package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.financial.*;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.FinancialReportService;
import com.churchmanager.service.FinancialTransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@RestController
@RequestMapping("/api/financial/transactions")
@RequiredArgsConstructor
@Tag(name = "Transações Financeiras", description = "Gestão de receitas e despesas, relatórios e dashboard financeiro")
public class FinancialTransactionController {

    private final FinancialTransactionService transactionService;
    private final FinancialReportService reportService;

    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ==================== 1. LISTAR TRANSAÇÕES ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Listar transações",
               description = "Retorna lista paginada de transações com filtros por período, tipo, categoria, forma de pagamento, membro e busca textual.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<PageResponse<FinancialTransactionResponseDTO>>> listTransactions(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Busca por descrição ou observações") @RequestParam(required = false) String search,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Tipo: income ou expense") @RequestParam(required = false) String type,
            @Parameter(description = "ID da categoria") @RequestParam(required = false) UUID categoryId,
            @Parameter(description = "Forma de pagamento") @RequestParam(required = false) String paymentMethod,
            @Parameter(description = "ID do membro") @RequestParam(required = false) UUID memberId,
            @Parameter(description = "Campo de ordenação") @RequestParam(defaultValue = "referenceDate") String sortBy,
            @Parameter(description = "Direção: asc ou desc") @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        FinancialTransactionFilterDTO filter = FinancialTransactionFilterDTO.builder()
                .search(search)
                .startDate(startDate)
                .endDate(endDate)
                .type(type)
                .categoryId(categoryId)
                .paymentMethod(paymentMethod)
                .memberId(memberId)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<FinancialTransactionResponseDTO> response =
                transactionService.listTransactions(filter, userDetails.getChurchId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER TRANSAÇÃO POR ID ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Obter transação por ID",
               description = "Retorna os detalhes completos de uma transação, incluindo categoria, membro e responsável pelo registro.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Transação encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Transação não encontrada")
    })
    public ResponseEntity<ApiResponse<FinancialTransactionResponseDTO>> getTransaction(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialTransactionResponseDTO response = transactionService.getTransaction(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. CRIAR TRANSAÇÃO ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Criar nova transação",
               description = "Registra uma nova receita ou despesa. Valida valor positivo, data e categoria. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Transação criada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<FinancialTransactionResponseDTO>> createTransaction(
            @Valid @RequestBody FinancialTransactionRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialTransactionResponseDTO response =
                transactionService.createTransaction(request, userDetails.getChurchId(), userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Transação registrada com sucesso!", response));
    }

    // ==================== 4. ATUALIZAR TRANSAÇÃO ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Atualizar transação",
               description = "Atualiza os dados de uma transação existente. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Transação atualizada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Transação não encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<FinancialTransactionResponseDTO>> updateTransaction(
            @PathVariable UUID id,
            @Valid @RequestBody FinancialTransactionRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialTransactionResponseDTO response =
                transactionService.updateTransaction(id, request, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Transação atualizada com sucesso!", response));
    }

    // ==================== 5. DELETAR TRANSAÇÃO ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Deletar transação",
               description = "Remove permanentemente uma transação financeira. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Transação removida com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Transação não encontrada")
    })
    public ResponseEntity<ApiResponse<Void>> deleteTransaction(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        transactionService.deleteTransaction(id, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok("Transação removida com sucesso!", null));
    }

    // ==================== 6. UPLOAD DE COMPROVANTE ====================

    @PostMapping(value = "/{id}/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Upload de comprovante",
               description = "Anexa um comprovante (PDF ou imagem) à transação. Tamanho máximo: 10MB. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Comprovante anexado com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Arquivo inválido"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Transação não encontrada")
    })
    public ResponseEntity<ApiResponse<FinancialTransactionResponseDTO>> uploadAttachment(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialTransactionResponseDTO response =
                transactionService.uploadAttachment(id, userDetails.getChurchId(), file);
        return ResponseEntity.ok(ApiResponse.ok("Comprovante anexado com sucesso!", response));
    }

    // ==================== 7. RESUMO FINANCEIRO ====================

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Resumo financeiro do período",
               description = "Retorna total de receitas, despesas, saldo e contagens para o período informado. Se não informado, considera todo o histórico.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resumo retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<FinancialSummaryDTO>> getSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        FinancialSummaryDTO response = transactionService.getSummary(userDetails.getChurchId(), startDate, endDate);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 8. RELATÓRIO DETALHADO ====================

    @GetMapping("/report")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Relatório financeiro detalhado",
               description = "Gera relatório completo do período com resumo, transações e agrupamentos por categoria, tipo e forma de pagamento.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Relatório gerado com sucesso")
    })
    public ResponseEntity<ApiResponse<FinancialReportDTO>> getReport(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Tipo: income ou expense") @RequestParam(required = false) String type,
            @Parameter(description = "ID da categoria") @RequestParam(required = false) UUID categoryId) {
        FinancialTransactionFilterDTO filter = buildReportFilter(startDate, endDate, type, categoryId);
        FinancialReportDTO response = transactionService.getReport(filter, userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 9. DASHBOARD ====================

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Dashboard financeiro",
               description = "Retorna indicadores do mês atual, saldo total, top categorias de receitas/despesas e evolução mensal dos últimos meses.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard retornado com sucesso")
    })
    public ResponseEntity<ApiResponse<FinancialDashboardDTO>> getDashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialDashboardDTO response = transactionService.getDashboard(userDetails.getChurchId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 10. EXPORTAR EXCEL ====================

    @GetMapping("/export/excel")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Exportar relatório em Excel",
               description = "Gera e baixa um arquivo Excel (.xlsx) com o relatório financeiro do período informado.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Arquivo gerado com sucesso")
    })
    public ResponseEntity<byte[]> exportExcel(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Tipo: income ou expense") @RequestParam(required = false) String type,
            @Parameter(description = "ID da categoria") @RequestParam(required = false) UUID categoryId) {
        FinancialTransactionFilterDTO filter = buildReportFilter(startDate, endDate, type, categoryId);
        FinancialReportDTO report = transactionService.getReport(filter, userDetails.getChurchId());
        byte[] content = reportService.exportToExcel(report);

        String filename = "relatorio_financeiro_" + LocalDate.now().format(FILE_DATE_FMT) + ".xlsx";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentLength(content.length);
        return ResponseEntity.ok().headers(headers).body(content);
    }

    // ==================== 11. EXPORTAR PDF ====================

    @GetMapping("/export/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Exportar relatório em PDF",
               description = "Gera e baixa um arquivo PDF com o relatório financeiro do período informado.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Arquivo gerado com sucesso")
    })
    public ResponseEntity<byte[]> exportPdf(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Data inicial (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Tipo: income ou expense") @RequestParam(required = false) String type,
            @Parameter(description = "ID da categoria") @RequestParam(required = false) UUID categoryId) {
        FinancialTransactionFilterDTO filter = buildReportFilter(startDate, endDate, type, categoryId);
        FinancialReportDTO report = transactionService.getReport(filter, userDetails.getChurchId());
        byte[] content = reportService.exportToPdf(report);

        String filename = "relatorio_financeiro_" + LocalDate.now().format(FILE_DATE_FMT) + ".pdf";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentLength(content.length);
        return ResponseEntity.ok().headers(headers).body(content);
    }

    // ==================== HELPERS ====================

    private FinancialTransactionFilterDTO buildReportFilter(LocalDate startDate, LocalDate endDate,
                                                            String type, UUID categoryId) {
        return FinancialTransactionFilterDTO.builder()
                .startDate(startDate)
                .endDate(endDate)
                .type(type)
                .categoryId(categoryId)
                .sortBy("referenceDate")
                .sortDir("desc")
                .build();
    }
}
