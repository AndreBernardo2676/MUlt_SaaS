package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.financial.FinancialCategoryRequestDTO;
import com.churchmanager.dto.financial.FinancialCategoryResponseDTO;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.FinancialCategory;
import com.churchmanager.entity.enums.TransactionType;
import com.churchmanager.exception.BadRequestException;
import com.churchmanager.exception.CategoryInUseException;
import com.churchmanager.exception.FinancialCategoryNotFoundException;
import com.churchmanager.repository.FinancialCategoryRepository;
import com.churchmanager.repository.FinancialTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FinancialCategoryServiceTest {

    @Mock private FinancialCategoryRepository categoryRepository;
    @Mock private FinancialTransactionRepository transactionRepository;

    @InjectMocks private FinancialCategoryService categoryService;

    private UUID tenantId;
    private UUID categoryId;
    private Tenant church;
    private FinancialCategory category;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        categoryId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        category = FinancialCategory.builder()
                .tenant(church)
                .name("Dízimos")
                .type(TransactionType.INCOME)
                .color("#22c55e")
                .icon("hand-coins")
                .isActive(true)
                .build();
        category.setId(categoryId);
        category.setCreatedAt(LocalDateTime.now());
    }

    private FinancialCategoryRequestDTO buildRequest(String name, String type) {
        FinancialCategoryRequestDTO dto = new FinancialCategoryRequestDTO();
        dto.setName(name);
        dto.setType(type);
        dto.setColor("#22c55e");
        dto.setIcon("hand-coins");
        dto.setIsActive(true);
        return dto;
    }

    // ==================== CREATE ====================

    @Nested
    @DisplayName("Criação de categoria")
    class Create {

        @Test
        @DisplayName("Deve criar categoria com sucesso")
        void shouldCreateCategory() {
            FinancialCategoryRequestDTO request = buildRequest("Dízimos", "income");
            when(categoryRepository.existsByTenantIdAndNameIgnoreCaseAndType(tenantId, "Dízimos", TransactionType.INCOME))
                    .thenReturn(false);
            when(categoryRepository.save(any(FinancialCategory.class))).thenReturn(category);

            FinancialCategoryResponseDTO response = categoryService.createCategory(request, tenantId);

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("Dízimos");
            assertThat(response.getType()).isEqualTo("income");
            verify(categoryRepository).save(any(FinancialCategory.class));
        }

        @Test
        @DisplayName("Deve lançar exceção ao criar categoria duplicada")
        void shouldThrowWhenDuplicate() {
            FinancialCategoryRequestDTO request = buildRequest("Dízimos", "income");
            when(categoryRepository.existsByTenantIdAndNameIgnoreCaseAndType(tenantId, "Dízimos", TransactionType.INCOME))
                    .thenReturn(true);

            assertThatThrownBy(() -> categoryService.createCategory(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Já existe uma categoria");
            verify(categoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar exceção ao criar com tipo inválido")
        void shouldThrowWhenInvalidType() {
            FinancialCategoryRequestDTO request = buildRequest("Teste", "invalid");

            assertThatThrownBy(() -> categoryService.createCategory(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Tipo inválido");
        }
    }

    // ==================== GET ====================

    @Nested
    @DisplayName("Busca de categoria")
    class Get {

        @Test
        @DisplayName("Deve retornar categoria por ID")
        void shouldGetCategory() {
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.of(category));
            when(transactionRepository.countByCategoryId(categoryId)).thenReturn(5L);

            FinancialCategoryResponseDTO response = categoryService.getCategory(categoryId, tenantId);

            assertThat(response.getId()).isEqualTo(categoryId);
            assertThat(response.getTransactionCount()).isEqualTo(5L);
        }

        @Test
        @DisplayName("Deve lançar exceção quando categoria não encontrada")
        void shouldThrowWhenNotFound() {
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> categoryService.getCategory(categoryId, tenantId))
                    .isInstanceOf(FinancialCategoryNotFoundException.class);
        }

        @Test
        @DisplayName("Deve listar categorias por tipo")
        void shouldListByType() {
            when(categoryRepository.findByTenantIdAndTypeOrderByNameAsc(tenantId, TransactionType.INCOME))
                    .thenReturn(List.of(category));
            when(transactionRepository.countByCategoryId(any())).thenReturn(0L);

            List<FinancialCategoryResponseDTO> result = categoryService.getCategoriesByType("income", tenantId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Dízimos");
        }

        @Test
        @DisplayName("Deve listar categorias paginadas")
        void shouldListPaged() {
            Page<FinancialCategory> page = new PageImpl<>(List.of(category), PageRequest.of(0, 20), 1);
            when(categoryRepository.findAllByTenantIdWithFilters(eq(tenantId), any(), any(), any(), any(Pageable.class)))
                    .thenReturn(page);
            when(transactionRepository.countByCategoryId(any())).thenReturn(0L);

            PageResponse<FinancialCategoryResponseDTO> result =
                    categoryService.listCategories("income", true, null, tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getTotalElements()).isEqualTo(1);
        }
    }

    // ==================== UPDATE ====================

    @Nested
    @DisplayName("Atualização de categoria")
    class Update {

        @Test
        @DisplayName("Deve atualizar categoria com sucesso")
        void shouldUpdate() {
            FinancialCategoryRequestDTO request = buildRequest("Dízimos e Ofertas", "income");
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.of(category));
            when(categoryRepository.existsByTenantIdAndNameIgnoreCaseAndType(tenantId, "Dízimos e Ofertas", TransactionType.INCOME))
                    .thenReturn(false);
            when(categoryRepository.save(any(FinancialCategory.class))).thenReturn(category);
            when(transactionRepository.countByCategoryId(categoryId)).thenReturn(0L);

            FinancialCategoryResponseDTO response = categoryService.updateCategory(categoryId, request, tenantId);

            assertThat(response).isNotNull();
            verify(categoryRepository).save(category);
        }

        @Test
        @DisplayName("Deve lançar exceção ao atualizar categoria inexistente")
        void shouldThrowWhenNotFound() {
            FinancialCategoryRequestDTO request = buildRequest("Teste", "income");
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> categoryService.updateCategory(categoryId, request, tenantId))
                    .isInstanceOf(FinancialCategoryNotFoundException.class);
        }
    }

    // ==================== DELETE ====================

    @Nested
    @DisplayName("Exclusão de categoria")
    class Delete {

        @Test
        @DisplayName("Deve excluir categoria sem transações")
        void shouldDelete() {
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.of(category));
            when(transactionRepository.countByCategoryId(categoryId)).thenReturn(0L);

            categoryService.deleteCategory(categoryId, tenantId);

            verify(categoryRepository).delete(category);
        }

        @Test
        @DisplayName("Deve lançar exceção ao excluir categoria com transações")
        void shouldThrowWhenInUse() {
            when(categoryRepository.findByIdAndTenantId(categoryId, tenantId)).thenReturn(Optional.of(category));
            when(transactionRepository.countByCategoryId(categoryId)).thenReturn(3L);

            assertThatThrownBy(() -> categoryService.deleteCategory(categoryId, tenantId))
                    .isInstanceOf(CategoryInUseException.class)
                    .hasMessageContaining("3 transação");
            verify(categoryRepository, never()).delete(any());
        }
    }

    // ==================== DEFAULT CATEGORIES ====================

    @Nested
    @DisplayName("Categorias padrão")
    class DefaultCategories {

        @Test
        @DisplayName("Deve criar categorias padrão para igreja nova")
        void shouldCreateDefaults() {
            when(categoryRepository.countByTenantId(tenantId)).thenReturn(0L);

            categoryService.createDefaultCategories(tenantId);

            // 4 receitas + 7 despesas = 11 categorias
            verify(categoryRepository, times(11)).save(any(FinancialCategory.class));
        }

        @Test
        @DisplayName("Não deve criar categorias padrão se já existirem")
        void shouldSkipWhenExisting() {
            when(categoryRepository.countByTenantId(tenantId)).thenReturn(5L);

            categoryService.createDefaultCategories(tenantId);

            verify(categoryRepository, never()).save(any());
        }
    }
}
