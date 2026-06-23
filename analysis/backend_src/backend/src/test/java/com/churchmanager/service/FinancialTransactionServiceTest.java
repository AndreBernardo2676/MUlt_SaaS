package com.churchmanager.service;

import com.churchmanager.dto.financial.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.FinancialCategory;
import com.churchmanager.entity.FinancialTransaction;
import com.churchmanager.entity.enums.PaymentMethod;
import com.churchmanager.entity.enums.TransactionType;
import com.churchmanager.exception.FinancialCategoryNotFoundException;
import com.churchmanager.exception.FinancialTransactionNotFoundException;
import com.churchmanager.exception.InvalidTransactionException;
import com.churchmanager.repository.FinancialCategoryRepository;
import com.churchmanager.repository.FinancialTransactionRepository;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FinancialTransactionServiceTest {

    @Mock private FinancialTransactionRepository transactionRepository;
    @Mock private FinancialCategoryRepository categoryRepository;
    @Mock private MemberRepository memberRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private FileStorageService fileStorageService;

    @InjectMocks private FinancialTransactionService transactionService;

    private UUID churchId;
    private UUID userId;
    private UUID transactionId;
    private UUID categoryId;
    private Tenant church;
    private FinancialCategory category;
    private FinancialTransaction transaction;

    @BeforeEach
    void setUp() {
        churchId = UUID.randomUUID();
        userId = UUID.randomUUID();
        transactionId = UUID.randomUUID();
        categoryId = UUID.randomUUID();

        church = new Tenant();
        church.setId(churchId);

        category = FinancialCategory.builder()
                .church(church).name("Dízimos").type(TransactionType.INCOME)
                .color("#22c55e").icon("hand-coins").isActive(true).build();
        category.setId(categoryId);

        transaction = FinancialTransaction.builder()
                .church(church)
                .type(TransactionType.INCOME)
                .amount(new BigDecimal("100.00"))
                .description("Dízimo do culto")
                .paymentMethod(PaymentMethod.PIX)
                .referenceDate(LocalDate.now())
                .notes("")
                .build();
        transaction.setId(transactionId);
        transaction.setCreatedAt(LocalDateTime.now());
        transaction.setUpdatedAt(LocalDateTime.now());
    }

    private FinancialTransactionRequestDTO buildRequest(String type, BigDecimal amount, LocalDate date) {
        FinancialTransactionRequestDTO dto = new FinancialTransactionRequestDTO();
        dto.setType(type);
        dto.setAmount(amount);
        dto.setDescription("Dízimo do culto");
        dto.setPaymentMethod("pix");
        dto.setReferenceDate(date);
        return dto;
    }

    // ==================== CREATE ====================

    @Nested
    @DisplayName("Criação de transação")
    class Create {

        @Test
        @DisplayName("Deve criar transação com sucesso")
        void shouldCreate() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("100.00"), LocalDate.now());
            when(transactionRepository.save(any(FinancialTransaction.class))).thenReturn(transaction);

            FinancialTransactionResponseDTO response = transactionService.createTransaction(request, churchId, userId);

            assertThat(response).isNotNull();
            assertThat(response.getAmount()).isEqualByComparingTo("100.00");
            assertThat(response.getType()).isEqualTo("income");
            verify(transactionRepository).save(any(FinancialTransaction.class));
        }

        @Test
        @DisplayName("Deve criar transação com categoria válida")
        void shouldCreateWithCategory() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("100.00"), LocalDate.now());
            request.setCategoryId(categoryId);
            when(categoryRepository.findByIdAndChurchId(categoryId, churchId)).thenReturn(Optional.of(category));
            when(transactionRepository.save(any(FinancialTransaction.class))).thenReturn(transaction);

            FinancialTransactionResponseDTO response = transactionService.createTransaction(request, churchId, userId);

            assertThat(response).isNotNull();
            verify(categoryRepository).findByIdAndChurchId(categoryId, churchId);
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor é zero")
        void shouldThrowWhenZeroAmount() {
            FinancialTransactionRequestDTO request = buildRequest("income", BigDecimal.ZERO, LocalDate.now());

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(InvalidTransactionException.class)
                    .hasMessageContaining("maior que zero");
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor é negativo")
        void shouldThrowWhenNegativeAmount() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("-50.00"), LocalDate.now());

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(InvalidTransactionException.class)
                    .hasMessageContaining("maior que zero");
        }

        @Test
        @DisplayName("Deve lançar exceção quando despesa tem data futura")
        void shouldThrowWhenExpenseFutureDate() {
            FinancialTransactionRequestDTO request = buildRequest("expense", new BigDecimal("100.00"), LocalDate.now().plusDays(5));

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(InvalidTransactionException.class)
                    .hasMessageContaining("não pode ser futura");
        }

        @Test
        @DisplayName("Deve lançar exceção quando categoria não pertence à igreja")
        void shouldThrowWhenCategoryNotFound() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("100.00"), LocalDate.now());
            request.setCategoryId(categoryId);
            when(categoryRepository.findByIdAndChurchId(categoryId, churchId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(FinancialCategoryNotFoundException.class);
        }

        @Test
        @DisplayName("Deve lançar exceção quando tipo da categoria diverge da transação")
        void shouldThrowWhenCategoryTypeMismatch() {
            FinancialTransactionRequestDTO request = buildRequest("expense", new BigDecimal("100.00"), LocalDate.now());
            request.setCategoryId(categoryId); // categoria é INCOME
            when(categoryRepository.findByIdAndChurchId(categoryId, churchId)).thenReturn(Optional.of(category));

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(InvalidTransactionException.class)
                    .hasMessageContaining("tipo");
        }

        @Test
        @DisplayName("Deve lançar exceção quando método de pagamento é inválido")
        void shouldThrowWhenInvalidPaymentMethod() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("100.00"), LocalDate.now());
            request.setPaymentMethod("bitcoin");

            assertThatThrownBy(() -> transactionService.createTransaction(request, churchId, userId))
                    .isInstanceOf(InvalidTransactionException.class)
                    .hasMessageContaining("Método de pagamento inválido");
        }
    }

    // ==================== GET / UPDATE / DELETE ====================

    @Nested
    @DisplayName("Busca, atualização e exclusão")
    class GetUpdateDelete {

        @Test
        @DisplayName("Deve retornar transação por ID")
        void shouldGet() {
            when(transactionRepository.findByIdAndChurchId(transactionId, churchId)).thenReturn(Optional.of(transaction));

            FinancialTransactionResponseDTO response = transactionService.getTransaction(transactionId, churchId);

            assertThat(response.getId()).isEqualTo(transactionId);
        }

        @Test
        @DisplayName("Deve lançar exceção quando transação não encontrada")
        void shouldThrowWhenNotFound() {
            when(transactionRepository.findByIdAndChurchId(transactionId, churchId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transactionService.getTransaction(transactionId, churchId))
                    .isInstanceOf(FinancialTransactionNotFoundException.class);
        }

        @Test
        @DisplayName("Deve atualizar transação com sucesso")
        void shouldUpdate() {
            FinancialTransactionRequestDTO request = buildRequest("income", new BigDecimal("150.00"), LocalDate.now());
            when(transactionRepository.findByIdAndChurchId(transactionId, churchId)).thenReturn(Optional.of(transaction));
            when(transactionRepository.save(any(FinancialTransaction.class))).thenReturn(transaction);

            FinancialTransactionResponseDTO response = transactionService.updateTransaction(transactionId, request, churchId);

            assertThat(response).isNotNull();
            verify(transactionRepository).save(transaction);
        }

        @Test
        @DisplayName("Deve excluir transação e seu comprovante")
        void shouldDeleteWithAttachment() {
            transaction.setAttachmentUrl("/uploads/attachments/file.pdf");
            when(transactionRepository.findByIdAndChurchId(transactionId, churchId)).thenReturn(Optional.of(transaction));

            transactionService.deleteTransaction(transactionId, churchId);

            verify(fileStorageService).deleteAttachment("/uploads/attachments/file.pdf");
            verify(transactionRepository).delete(transaction);
        }

        @Test
        @DisplayName("Deve fazer upload de comprovante")
        void shouldUploadAttachment() {
            when(transactionRepository.findByIdAndChurchId(transactionId, churchId)).thenReturn(Optional.of(transaction));
            when(fileStorageService.storeAttachment(any())).thenReturn("/uploads/attachments/new.pdf");
            when(transactionRepository.save(any(FinancialTransaction.class))).thenReturn(transaction);

            FinancialTransactionResponseDTO response =
                    transactionService.uploadAttachment(transactionId, churchId, null);

            assertThat(response).isNotNull();
            verify(fileStorageService).storeAttachment(any());
        }
    }

    // ==================== SUMMARY ====================

    @Nested
    @DisplayName("Resumo financeiro")
    class Summary {

        @Test
        @DisplayName("Deve calcular resumo corretamente")
        void shouldCalculateSummary() {
            LocalDate start = LocalDate.now().minusMonths(1);
            LocalDate end = LocalDate.now();
            when(transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, start, end))
                    .thenReturn(new BigDecimal("1000.00"));
            when(transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, start, end))
                    .thenReturn(new BigDecimal("400.00"));
            when(transactionRepository.countByTypeAndPeriod(churchId, TransactionType.INCOME, start, end))
                    .thenReturn(10L);
            when(transactionRepository.countByTypeAndPeriod(churchId, TransactionType.EXPENSE, start, end))
                    .thenReturn(4L);

            FinancialSummaryDTO summary = transactionService.getSummary(churchId, start, end);

            assertThat(summary.getTotalIncome()).isEqualByComparingTo("1000.00");
            assertThat(summary.getTotalExpense()).isEqualByComparingTo("400.00");
            assertThat(summary.getBalance()).isEqualByComparingTo("600.00");
            assertThat(summary.getIncomeCount()).isEqualTo(10L);
            assertThat(summary.getExpenseCount()).isEqualTo(4L);
            assertThat(summary.getTotalCount()).isEqualTo(14L);
        }
    }
}
