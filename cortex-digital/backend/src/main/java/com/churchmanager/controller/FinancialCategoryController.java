package com.churchmanager.controller;

import com.churchmanager.dto.ApiResponse;
import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.financial.FinancialCategoryRequestDTO;
import com.churchmanager.dto.financial.FinancialCategoryResponseDTO;
import com.churchmanager.security.CustomUserDetails;
import com.churchmanager.service.FinancialCategoryService;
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
@RequestMapping("/api/financial/categories")
@RequiredArgsConstructor
@Tag(name = "Categorias Financeiras", description = "Gestão de categorias de receitas e despesas")
public class FinancialCategoryController {

    private final FinancialCategoryService categoryService;

    // ==================== 1. LISTAR CATEGORIAS ====================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Listar categorias financeiras",
               description = "Retorna lista paginada de categorias com filtros por tipo (income/expense), status e busca textual.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Não autenticado"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<PageResponse<FinancialCategoryResponseDTO>>> listCategories(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Tipo: income ou expense") @RequestParam(required = false) String type,
            @Parameter(description = "Filtrar por status ativo/inativo") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "Busca por nome") @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PageResponse<FinancialCategoryResponseDTO> response =
                categoryService.listCategories(type, isActive, search, userDetails.getTenantId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 2. OBTER CATEGORIA POR ID ====================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Obter categoria por ID",
               description = "Retorna os detalhes de uma categoria financeira, incluindo a contagem de transações associadas.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categoria encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Categoria não encontrada")
    })
    public ResponseEntity<ApiResponse<FinancialCategoryResponseDTO>> getCategory(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialCategoryResponseDTO response = categoryService.getCategory(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 3. LISTAR POR TIPO ====================

    @GetMapping("/by-type/{type}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER', 'SECRETARY')")
    @Operation(summary = "Listar categorias por tipo",
               description = "Retorna todas as categorias ativas de um determinado tipo (income ou expense), ordenadas por nome. Útil para preencher selects no frontend.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Tipo inválido")
    })
    public ResponseEntity<ApiResponse<List<FinancialCategoryResponseDTO>>> getCategoriesByType(
            @Parameter(description = "Tipo: income ou expense") @PathVariable String type,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<FinancialCategoryResponseDTO> response =
                categoryService.getCategoriesByType(type, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ==================== 4. CRIAR CATEGORIA ====================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Criar nova categoria",
               description = "Cadastra uma nova categoria de receita ou despesa. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Categoria criada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos ou categoria duplicada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sem permissão")
    })
    public ResponseEntity<ApiResponse<FinancialCategoryResponseDTO>> createCategory(
            @Valid @RequestBody FinancialCategoryRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialCategoryResponseDTO response = categoryService.createCategory(request, userDetails.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Categoria criada com sucesso!", response));
    }

    // ==================== 5. ATUALIZAR CATEGORIA ====================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Atualizar categoria",
               description = "Atualiza os dados de uma categoria existente. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categoria atualizada com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<ApiResponse<FinancialCategoryResponseDTO>> updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody FinancialCategoryRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FinancialCategoryResponseDTO response = categoryService.updateCategory(id, request, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Categoria atualizada com sucesso!", response));
    }

    // ==================== 6. DELETAR CATEGORIA ====================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PASTOR', 'TREASURER')")
    @Operation(summary = "Deletar categoria",
               description = "Remove uma categoria financeira. Não é permitido deletar categorias que possuem transações associadas. Requer role ADMIN, PASTOR ou TREASURER.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categoria removida com sucesso"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Categoria possui transações associadas")
    })
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        categoryService.deleteCategory(id, userDetails.getTenantId());
        return ResponseEntity.ok(ApiResponse.ok("Categoria removida com sucesso!", null));
    }
}
