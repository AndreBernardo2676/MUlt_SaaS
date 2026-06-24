package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.financial.*;
import com.churchmanager.entity.*;
import com.churchmanager.entity.enums.PaymentMethod;
import com.churchmanager.entity.enums.TransactionType;
import com.churchmanager.exception.*;
import com.churchmanager.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinancialTransactionService {

    private final FinancialTransactionRepository transactionRepository;
    private final FinancialCategoryRepository categoryRepository;
    private final MemberRepository memberRepository;
    private final UserProfileRepository userProfileRepository;
    private final FileStorageService fileStorageService;

    private static final Locale PT_BR = new Locale("pt", "BR");

    // ==================== CRUD ====================

    @Transactional
    public FinancialTransactionResponseDTO createTransaction(
            FinancialTransactionRequestDTO request, UUID tenantId, UUID userId) {

        TransactionType type = parseType(request.getType());
        PaymentMethod paymentMethod = parsePaymentMethod(request.getPaymentMethod());

        validateBusinessRules(request, type);

        Tenant church = new Tenant();
        church.setId(tenantId);

        FinancialTransaction.FinancialTransactionBuilder builder = FinancialTransaction.builder()
                .tenant(church)
                .type(type)
                .amount(request.getAmount())
                .description(request.getDescription().trim())
                .paymentMethod(paymentMethod)
                .referenceDate(request.getReferenceDate())
                .notes(request.getNotes() != null ? request.getNotes() : "");

        // Categoria (opcional, mas se informada deve pertencer à igreja e ter o mesmo tipo)
        if (request.getCategoryId() != null) {
            FinancialCategory category = categoryRepository
                    .findByIdAndTenantId(request.getCategoryId(), tenantId)
                    .orElseThrow(() -> new FinancialCategoryNotFoundException(request.getCategoryId()));
            if (category.getType() != type) {
                throw new InvalidTransactionException(
                    "A categoria selecionada é do tipo '" + category.getType().getValue() +
                    "', mas a transação é do tipo '" + type.getValue() + "'.");
            }
            builder.category(category);
        }

        // Membro (opcional)
        if (request.getMemberId() != null) {
            Customer member = memberRepository.findByIdAndTenantId(request.getMemberId(), tenantId)
                    .orElseThrow(() -> new MemberNotFoundException(request.getMemberId()));
            builder.member(member);
        }

        // Usuário que criou
        if (userId != null) {
            userProfileRepository.findById(userId).ifPresent(builder::createdBy);
        }

        FinancialTransaction transaction = transactionRepository.save(builder.build());
        log.info("Transação financeira criada: {} - {} R$ {}",
                transaction.getId(), type.getValue(), transaction.getAmount());
        return mapToResponse(transaction);
    }

    @Transactional(readOnly = true)
    public FinancialTransactionResponseDTO getTransaction(UUID id, UUID tenantId) {
        return mapToResponse(findTransactionOrThrow(id, tenantId));
    }

    @Transactional
    public FinancialTransactionResponseDTO updateTransaction(
            UUID id, FinancialTransactionRequestDTO request, UUID tenantId) {

        FinancialTransaction transaction = findTransactionOrThrow(id, tenantId);
        TransactionType type = parseType(request.getType());
        PaymentMethod paymentMethod = parsePaymentMethod(request.getPaymentMethod());

        validateBusinessRules(request, type);

        transaction.setType(type);
        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription().trim());
        transaction.setPaymentMethod(paymentMethod);
        transaction.setReferenceDate(request.getReferenceDate());
        if (request.getNotes() != null) transaction.setNotes(request.getNotes());

        // Categoria
        if (request.getCategoryId() != null) {
            FinancialCategory category = categoryRepository
                    .findByIdAndTenantId(request.getCategoryId(), tenantId)
                    .orElseThrow(() -> new FinancialCategoryNotFoundException(request.getCategoryId()));
            if (category.getType() != type) {
                throw new InvalidTransactionException(
                    "A categoria selecionada é do tipo '" + category.getType().getValue() +
                    "', mas a transação é do tipo '" + type.getValue() + "'.");
            }
            transaction.setCategory(category);
        } else {
            transaction.setCategory(null);
        }

        // Membro
        if (request.getMemberId() != null) {
            Customer member = memberRepository.findByIdAndTenantId(request.getMemberId(), tenantId)
                    .orElseThrow(() -> new MemberNotFoundException(request.getMemberId()));
            transaction.setMember(member);
        } else {
            transaction.setMember(null);
        }

        transaction = transactionRepository.save(transaction);
        log.info("Transação financeira atualizada: {}", id);
        return mapToResponse(transaction);
    }

    @Transactional
    public void deleteTransaction(UUID id, UUID tenantId) {
        FinancialTransaction transaction = findTransactionOrThrow(id, tenantId);
        if (transaction.getAttachmentUrl() != null) {
            fileStorageService.deleteAttachment(transaction.getAttachmentUrl());
        }
        transactionRepository.delete(transaction);
        log.info("Transação financeira excluída: {}", id);
    }

    // ==================== UPLOAD DE COMPROVANTE ====================

    @Transactional
    public FinancialTransactionResponseDTO uploadAttachment(UUID id, UUID tenantId, MultipartFile file) {
        FinancialTransaction transaction = findTransactionOrThrow(id, tenantId);

        if (transaction.getAttachmentUrl() != null) {
            fileStorageService.deleteAttachment(transaction.getAttachmentUrl());
        }

        String url = fileStorageService.storeAttachment(file);
        transaction.setAttachmentUrl(url);
        transaction = transactionRepository.save(transaction);
        log.info("Comprovante anexado à transação: {}", id);
        return mapToResponse(transaction);
    }

    // ==================== LISTAGEM COM FILTROS ====================

    @Transactional(readOnly = true)
    public PageResponse<FinancialTransactionResponseDTO> listTransactions(
            FinancialTransactionFilterDTO filter, UUID tenantId, int page, int size) {

        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<FinancialTransaction> txPage = transactionRepository.findAllByTenantIdWithFilters(
                tenantId,
                parseTypeNullable(filter.getType()),
                filter.getCategoryId(),
                parsePaymentMethodNullable(filter.getPaymentMethod()),
                filter.getMemberId(),
                filter.getStartDate(),
                filter.getEndDate(),
                (filter.getSearch() != null && !filter.getSearch().isBlank()) ? filter.getSearch() : null,
                pageable);

        List<FinancialTransactionResponseDTO> content = txPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PageResponse.<FinancialTransactionResponseDTO>builder()
                .content(content)
                .page(txPage.getNumber())
                .size(txPage.getSize())
                .totalElements(txPage.getTotalElements())
                .totalPages(txPage.getTotalPages())
                .first(txPage.isFirst())
                .last(txPage.isLast())
                .build();
    }

    // ==================== RESUMO FINANCEIRO ====================

    @Transactional(readOnly = true)
    public FinancialSummaryDTO getSummary(UUID tenantId, LocalDate startDate, LocalDate endDate) {
        BigDecimal totalIncome = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.INCOME, startDate, endDate);
        BigDecimal totalExpense = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.EXPENSE, startDate, endDate);
        long incomeCount = transactionRepository.countByTypeAndPeriod(tenantId, TransactionType.INCOME, startDate, endDate);
        long expenseCount = transactionRepository.countByTypeAndPeriod(tenantId, TransactionType.EXPENSE, startDate, endDate);

        return FinancialSummaryDTO.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .balance(totalIncome.subtract(totalExpense))
                .incomeCount(incomeCount)
                .expenseCount(expenseCount)
                .totalCount(incomeCount + expenseCount)
                .build();
    }

    // ==================== RELATÓRIO DETALHADO ====================

    @Transactional(readOnly = true)
    public FinancialReportDTO getReport(FinancialTransactionFilterDTO filter, UUID tenantId) {
        LocalDate startDate = filter.getStartDate();
        LocalDate endDate = filter.getEndDate();

        FinancialSummaryDTO summary = getSummary(tenantId, startDate, endDate);

        List<FinancialTransaction> transactions = transactionRepository.findAllByTenantIdWithFiltersNoPage(
                tenantId,
                parseTypeNullable(filter.getType()),
                filter.getCategoryId(),
                parsePaymentMethodNullable(filter.getPaymentMethod()),
                filter.getMemberId(),
                startDate,
                endDate,
                (filter.getSearch() != null && !filter.getSearch().isBlank()) ? filter.getSearch() : null);

        List<FinancialTransactionResponseDTO> txDtos = transactions.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        // Por categoria (receitas + despesas)
        List<FinancialReportDTO.GroupedAmount> byCategory = new ArrayList<>();
        byCategory.addAll(mapGroupedCategory(transactionRepository.sumGroupedByCategory(tenantId, TransactionType.INCOME, startDate, endDate), "income"));
        byCategory.addAll(mapGroupedCategory(transactionRepository.sumGroupedByCategory(tenantId, TransactionType.EXPENSE, startDate, endDate), "expense"));

        // Por tipo
        List<FinancialReportDTO.GroupedAmount> byType = List.of(
                FinancialReportDTO.GroupedAmount.builder()
                        .label("Receitas").type("income")
                        .amount(summary.getTotalIncome()).count(summary.getIncomeCount()).build(),
                FinancialReportDTO.GroupedAmount.builder()
                        .label("Despesas").type("expense")
                        .amount(summary.getTotalExpense()).count(summary.getExpenseCount()).build()
        );

        // Por método de pagamento
        List<FinancialReportDTO.GroupedAmount> byPaymentMethod =
                transactionRepository.sumGroupedByPaymentMethod(tenantId, startDate, endDate).stream()
                        .map(row -> FinancialReportDTO.GroupedAmount.builder()
                                .label(row[0] != null ? ((PaymentMethod) row[0]).getValue() : "n/a")
                                .type(row[1] != null ? ((TransactionType) row[1]).getValue() : null)
                                .amount(toBigDecimal(row[2]))
                                .count(toLong(row[3]))
                                .build())
                        .collect(Collectors.toList());

        return FinancialReportDTO.builder()
                .startDate(startDate)
                .endDate(endDate)
                .generatedAt(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .summary(summary)
                .transactions(txDtos)
                .byCategory(byCategory)
                .byType(byType)
                .byPaymentMethod(byPaymentMethod)
                .build();
    }

    // ==================== DASHBOARD ====================

    @Transactional(readOnly = true)
    public FinancialDashboardDTO getDashboard(UUID tenantId) {
        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);
        LocalDate monthEnd = now.withDayOfMonth(now.lengthOfMonth());
        LocalDate yearStart = now.withDayOfYear(1);
        LocalDate yearEnd = now.withDayOfYear(now.lengthOfYear());

        // Mês atual
        BigDecimal monthIncome = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.INCOME, monthStart, monthEnd);
        BigDecimal monthExpense = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.EXPENSE, monthStart, monthEnd);

        // Ano atual
        BigDecimal yearIncome = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.INCOME, yearStart, yearEnd);
        BigDecimal yearExpense = transactionRepository.sumByTypeAndPeriod(tenantId, TransactionType.EXPENSE, yearStart, yearEnd);

        // Saldo geral acumulado
        BigDecimal totalIncome = transactionRepository.sumByType(tenantId, TransactionType.INCOME);
        BigDecimal totalExpense = transactionRepository.sumByType(tenantId, TransactionType.EXPENSE);

        // Distribuição por categoria (ano atual)
        List<FinancialDashboardDTO.CategoryAmount> incomeByCategory =
                mapDashboardCategory(transactionRepository.sumGroupedByCategory(tenantId, TransactionType.INCOME, yearStart, yearEnd));
        List<FinancialDashboardDTO.CategoryAmount> expenseByCategory =
                mapDashboardCategory(transactionRepository.sumGroupedByCategory(tenantId, TransactionType.EXPENSE, yearStart, yearEnd));

        // Top 5
        List<FinancialDashboardDTO.CategoryAmount> topIncome = incomeByCategory.stream().limit(5).collect(Collectors.toList());
        List<FinancialDashboardDTO.CategoryAmount> topExpense = expenseByCategory.stream().limit(5).collect(Collectors.toList());

        // Evolução dos últimos 12 meses
        List<FinancialDashboardDTO.MonthlyEvolution> evolution = buildMonthlyEvolution(tenantId);

        return FinancialDashboardDTO.builder()
                .currentMonthIncome(monthIncome)
                .currentMonthExpense(monthExpense)
                .currentMonthBalance(monthIncome.subtract(monthExpense))
                .currentYearIncome(yearIncome)
                .currentYearExpense(yearExpense)
                .currentYearBalance(yearIncome.subtract(yearExpense))
                .totalBalance(totalIncome.subtract(totalExpense))
                .topIncomeCategories(topIncome)
                .topExpenseCategories(topExpense)
                .monthlyEvolution(evolution)
                .incomeByCategory(incomeByCategory)
                .expenseByCategory(expenseByCategory)
                .build();
    }

    private List<FinancialDashboardDTO.MonthlyEvolution> buildMonthlyEvolution(UUID tenantId) {
        YearMonth current = YearMonth.now();
        YearMonth start = current.minusMonths(11);
        LocalDate startDate = start.atDay(1);

        // Mapa: "yyyy-MM" -> [income, expense]
        Map<String, BigDecimal[]> map = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            YearMonth ym = start.plusMonths(i);
            map.put(ym.toString(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        for (Object[] row : transactionRepository.sumGroupedByMonth(tenantId, startDate)) {
            int year = toInt(row[0]);
            int month = toInt(row[1]);
            TransactionType type = (TransactionType) row[2];
            BigDecimal amount = toBigDecimal(row[3]);
            String key = String.format("%04d-%02d", year, month);
            BigDecimal[] vals = map.get(key);
            if (vals != null) {
                if (type == TransactionType.INCOME) vals[0] = vals[0].add(amount);
                else vals[1] = vals[1].add(amount);
            }
        }

        List<FinancialDashboardDTO.MonthlyEvolution> result = new ArrayList<>();
        for (Map.Entry<String, BigDecimal[]> entry : map.entrySet()) {
            YearMonth ym = YearMonth.parse(entry.getKey());
            String label = ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR) + "/" + ym.getYear();
            BigDecimal income = entry.getValue()[0];
            BigDecimal expense = entry.getValue()[1];
            result.add(FinancialDashboardDTO.MonthlyEvolution.builder()
                    .month(entry.getKey())
                    .monthLabel(label)
                    .income(income)
                    .expense(expense)
                    .balance(income.subtract(expense))
                    .build());
        }
        return result;
    }

    // ==================== VALIDAÇÕES DE NEGÓCIO ====================

    private void validateBusinessRules(FinancialTransactionRequestDTO request, TransactionType type) {
        // Valor deve ser > 0 (também validado por @DecimalMin, dupla checagem)
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("O valor da transação deve ser maior que zero.");
        }

        // Data não pode ser futura para despesas
        if (request.getReferenceDate() == null) {
            throw new InvalidTransactionException("A data de referência é obrigatória.");
        }
        if (type == TransactionType.EXPENSE && request.getReferenceDate().isAfter(LocalDate.now())) {
            throw new InvalidTransactionException("A data de uma despesa não pode ser futura.");
        }
    }

    // ==================== HELPERS ====================

    private FinancialTransaction findTransactionOrThrow(UUID id, UUID tenantId) {
        return transactionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new FinancialTransactionNotFoundException(id));
    }

    private TransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            throw new InvalidTransactionException("Tipo é obrigatório. Valores permitidos: income, expense.");
        }
        try {
            return TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidTransactionException("Tipo inválido: '" + type + "'. Valores permitidos: income, expense.");
        }
    }

    private TransactionType parseTypeNullable(String type) {
        if (type == null || type.isBlank()) return null;
        try {
            return TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private PaymentMethod parsePaymentMethod(String pm) {
        if (pm == null || pm.isBlank()) {
            throw new InvalidTransactionException("Método de pagamento é obrigatório.");
        }
        try {
            return PaymentMethod.valueOf(pm.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidTransactionException(
                "Método de pagamento inválido: '" + pm + "'. Valores permitidos: cash, debit, credit, pix, transfer, check.");
        }
    }

    private PaymentMethod parsePaymentMethodNullable(String pm) {
        if (pm == null || pm.isBlank()) return null;
        try {
            return PaymentMethod.valueOf(pm.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Sort buildSort(FinancialTransactionFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "referenceDate";

        Map<String, String> validFields = Map.of(
                "referenceDate", "referenceDate",
                "date", "referenceDate",
                "amount", "amount",
                "description", "description",
                "createdAt", "createdAt",
                "type", "type"
        );
        String field = validFields.getOrDefault(sortBy, "referenceDate");
        Sort.Direction direction = "asc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private List<FinancialReportDTO.GroupedAmount> mapGroupedCategory(List<Object[]> rows, String type) {
        return rows.stream()
                .map(row -> FinancialReportDTO.GroupedAmount.builder()
                        .label(row[1] != null ? (String) row[1] : "Sem categoria")
                        .type(type)
                        .amount(toBigDecimal(row[3]))
                        .count(toLong(row[4]))
                        .build())
                .collect(Collectors.toList());
    }

    private List<FinancialDashboardDTO.CategoryAmount> mapDashboardCategory(List<Object[]> rows) {
        return rows.stream()
                .map(row -> FinancialDashboardDTO.CategoryAmount.builder()
                        .categoryId(row[0] != null ? row[0].toString() : null)
                        .categoryName(row[1] != null ? (String) row[1] : "Sem categoria")
                        .color(row[2] != null ? (String) row[2] : "#94a3b8")
                        .amount(toBigDecimal(row[3]))
                        .count(toLong(row[4]))
                        .build())
                .collect(Collectors.toList());
    }

    private FinancialTransactionResponseDTO mapToResponse(FinancialTransaction t) {
        FinancialCategoryResponseDTO categoryDto = null;
        if (t.getCategory() != null) {
            FinancialCategory c = t.getCategory();
            categoryDto = FinancialCategoryResponseDTO.builder()
                    .id(c.getId())
                    .name(c.getName())
                    .type(c.getType().getValue())
                    .color(c.getColor())
                    .icon(c.getIcon())
                    .isActive(c.getIsActive())
                    .tenantId(c.getTenant().getId())
                    .createdAt(c.getCreatedAt())
                    .build();
        }

        UUID memberId = null;
        String memberName = null;
        if (t.getMember() != null) {
            memberId = t.getMember().getId();
            memberName = t.getMember().getFullName();
        }

        UUID createdById = null;
        String createdByName = null;
        if (t.getCreatedBy() != null) {
            createdById = t.getCreatedBy().getId();
            createdByName = t.getCreatedBy().getFullName();
        }

        return FinancialTransactionResponseDTO.builder()
                .id(t.getId())
                .type(t.getType().getValue())
                .amount(t.getAmount())
                .description(t.getDescription())
                .paymentMethod(t.getPaymentMethod() != null ? t.getPaymentMethod().getValue() : null)
                .referenceDate(t.getReferenceDate())
                .notes(t.getNotes())
                .attachmentUrl(t.getAttachmentUrl())
                .tenantId(t.getTenant().getId())
                .category(categoryDto)
                .memberId(memberId)
                .memberName(memberName)
                .createdById(createdById)
                .createdByName(createdByName)
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }

    // Conversores seguros para resultados de agregação
    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(o.toString());
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }

    private int toInt(Object o) {
        if (o == null) return 0;
        if (o instanceof Number n) return n.intValue();
        return Integer.parseInt(o.toString());
    }
}
