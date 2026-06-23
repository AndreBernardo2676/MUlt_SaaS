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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinancialCategoryService {

    private final FinancialCategoryRepository categoryRepository;
    private final FinancialTransactionRepository transactionRepository;

    // ==================== CATEGORIAS PADRÃO ====================

    /**
     * Categorias padrão criadas ao registrar uma nova igreja.
     * Pode ser chamado por AuthService no registro.
     */
    @Transactional
    public void createDefaultCategories(UUID churchId) {
        if (categoryRepository.countByChurchId(churchId) > 0) {
            log.info("Igreja {} já possui categorias. Pulando criação de padrões.", churchId);
            return;
        }

        Tenant church = new Tenant();
        church.setId(churchId);

        // Receitas
        String[][] incomes = {
            {"Dízimos", "#22c55e", "hand-coins"},
            {"Ofertas", "#16a34a", "gift"},
            {"Doações", "#15803d", "heart-handshake"},
            {"Campanhas", "#65a30d", "megaphone"}
        };
        // Despesas
        String[][] expenses = {
            {"Aluguel", "#ef4444", "home"},
            {"Água", "#3b82f6", "droplet"},
            {"Luz", "#eab308", "zap"},
            {"Internet/Telefone", "#8b5cf6", "wifi"},
            {"Manutenção", "#f97316", "wrench"},
            {"Salários", "#ec4899", "users"},
            {"Materiais", "#14b8a6", "package"}
        };

        for (String[] c : incomes) {
            categoryRepository.save(FinancialCategory.builder()
                    .church(church).name(c[0]).type(TransactionType.INCOME)
                    .color(c[1]).icon(c[2]).isActive(true).build());
        }
        for (String[] c : expenses) {
            categoryRepository.save(FinancialCategory.builder()
                    .church(church).name(c[0]).type(TransactionType.EXPENSE)
                    .color(c[1]).icon(c[2]).isActive(true).build());
        }
        log.info("Categorias financeiras padrão criadas para igreja: {}", churchId);
    }

    // ==================== CRUD ====================

    @Transactional
    public FinancialCategoryResponseDTO createCategory(FinancialCategoryRequestDTO request, UUID churchId) {
        TransactionType type = parseType(request.getType());

        if (categoryRepository.existsByChurchIdAndNameIgnoreCaseAndType(churchId, request.getName().trim(), type)) {
            throw new BadRequestException(
                String.format("Já existe uma categoria de %s com o nome '%s'.",
                    type.getValue(), request.getName().trim()));
        }

        Tenant church = new Tenant();
        church.setId(churchId);

        FinancialCategory category = FinancialCategory.builder()
                .church(church)
                .name(request.getName().trim())
                .type(type)
                .color(request.getColor() != null && !request.getColor().isBlank() ? request.getColor() : "#3b82f6")
                .icon(request.getIcon() != null && !request.getIcon().isBlank() ? request.getIcon() : "circle")
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        category = categoryRepository.save(category);
        log.info("Categoria financeira criada: {} ({})", category.getName(), category.getId());
        return mapToResponse(category, 0L);
    }

    @Transactional(readOnly = true)
    public FinancialCategoryResponseDTO getCategory(UUID id, UUID churchId) {
        FinancialCategory category = findCategoryOrThrow(id, churchId);
        long count = transactionRepository.countByCategoryId(id);
        return mapToResponse(category, count);
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancialCategoryResponseDTO> listCategories(
            String type, Boolean isActive, String search, UUID churchId, int page, int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        TransactionType typeEnum = (type != null && !type.isBlank()) ? parseType(type) : null;
        String searchTerm = (search != null && !search.isBlank()) ? search : null;

        Page<FinancialCategory> categoryPage = categoryRepository.findAllByChurchIdWithFilters(
                churchId, typeEnum, isActive, searchTerm, pageable);

        List<FinancialCategoryResponseDTO> content = categoryPage.getContent().stream()
                .map(c -> mapToResponse(c, transactionRepository.countByCategoryId(c.getId())))
                .collect(Collectors.toList());

        return PageResponse.<FinancialCategoryResponseDTO>builder()
                .content(content)
                .page(categoryPage.getNumber())
                .size(categoryPage.getSize())
                .totalElements(categoryPage.getTotalElements())
                .totalPages(categoryPage.getTotalPages())
                .first(categoryPage.isFirst())
                .last(categoryPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public List<FinancialCategoryResponseDTO> getCategoriesByType(String type, UUID churchId) {
        TransactionType typeEnum = parseType(type);
        return categoryRepository.findByChurchIdAndTypeOrderByNameAsc(churchId, typeEnum).stream()
                .map(c -> mapToResponse(c, transactionRepository.countByCategoryId(c.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public FinancialCategoryResponseDTO updateCategory(UUID id, FinancialCategoryRequestDTO request, UUID churchId) {
        FinancialCategory category = findCategoryOrThrow(id, churchId);
        TransactionType type = parseType(request.getType());

        // Verificar duplicidade de nome (excluindo a própria categoria)
        if (!category.getName().equalsIgnoreCase(request.getName().trim()) || category.getType() != type) {
            if (categoryRepository.existsByChurchIdAndNameIgnoreCaseAndType(churchId, request.getName().trim(), type)) {
                throw new BadRequestException(
                    String.format("Já existe uma categoria de %s com o nome '%s'.",
                        type.getValue(), request.getName().trim()));
            }
        }

        category.setName(request.getName().trim());
        category.setType(type);
        if (request.getColor() != null && !request.getColor().isBlank()) category.setColor(request.getColor());
        if (request.getIcon() != null && !request.getIcon().isBlank()) category.setIcon(request.getIcon());
        if (request.getIsActive() != null) category.setIsActive(request.getIsActive());

        category = categoryRepository.save(category);
        long count = transactionRepository.countByCategoryId(id);
        log.info("Categoria financeira atualizada: {}", id);
        return mapToResponse(category, count);
    }

    @Transactional
    public void deleteCategory(UUID id, UUID churchId) {
        FinancialCategory category = findCategoryOrThrow(id, churchId);

        long transactionCount = transactionRepository.countByCategoryId(id);
        if (transactionCount > 0) {
            throw new CategoryInUseException(transactionCount);
        }

        categoryRepository.delete(category);
        log.info("Categoria financeira excluída: {}", id);
    }

    // ==================== HELPERS ====================

    private FinancialCategory findCategoryOrThrow(UUID id, UUID churchId) {
        return categoryRepository.findByIdAndChurchId(id, churchId)
                .orElseThrow(() -> new FinancialCategoryNotFoundException(id));
    }

    private TransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            throw new BadRequestException("Tipo é obrigatório. Valores permitidos: income, expense.");
        }
        try {
            return TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Tipo inválido: '" + type + "'. Valores permitidos: income, expense.");
        }
    }

    private FinancialCategoryResponseDTO mapToResponse(FinancialCategory category, long transactionCount) {
        return FinancialCategoryResponseDTO.builder()
                .id(category.getId())
                .name(category.getName())
                .type(category.getType().getValue())
                .color(category.getColor())
                .icon(category.getIcon())
                .isActive(category.getIsActive())
                .churchId(category.getChurch().getId())
                .transactionCount(transactionCount)
                .createdAt(category.getCreatedAt())
                .build();
    }
}
