package com.churchmanager.repository;

import com.churchmanager.entity.FinancialTransaction;
import com.churchmanager.entity.enums.PaymentMethod;
import com.churchmanager.entity.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FinancialTransactionRepository extends JpaRepository<FinancialTransaction, UUID> {

    Optional<FinancialTransaction> findByIdAndChurchId(UUID id, UUID churchId);

    // ==================== LISTAGEM COM FILTROS ====================

    @Query("SELECT t FROM FinancialTransaction t WHERE t.church.id = :churchId " +
           "AND (:type IS NULL OR t.type = :type) " +
           "AND (:categoryId IS NULL OR t.category.id = :categoryId) " +
           "AND (:paymentMethod IS NULL OR t.paymentMethod = :paymentMethod) " +
           "AND (:memberId IS NULL OR t.member.id = :memberId) " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate) " +
           "AND (:search IS NULL OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(t.notes) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<FinancialTransaction> findAllByChurchIdWithFilters(
            @Param("churchId") UUID churchId,
            @Param("type") TransactionType type,
            @Param("categoryId") UUID categoryId,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("memberId") UUID memberId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("search") String search,
            Pageable pageable);

    // Versão lista (sem paginação) para relatórios/exportação
    @Query("SELECT t FROM FinancialTransaction t WHERE t.church.id = :churchId " +
           "AND (:type IS NULL OR t.type = :type) " +
           "AND (:categoryId IS NULL OR t.category.id = :categoryId) " +
           "AND (:paymentMethod IS NULL OR t.paymentMethod = :paymentMethod) " +
           "AND (:memberId IS NULL OR t.member.id = :memberId) " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate) " +
           "AND (:search IS NULL OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(t.notes) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY t.referenceDate DESC")
    List<FinancialTransaction> findAllByChurchIdWithFiltersNoPage(
            @Param("churchId") UUID churchId,
            @Param("type") TransactionType type,
            @Param("categoryId") UUID categoryId,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("memberId") UUID memberId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("search") String search);

    long countByCategoryId(UUID categoryId);

    // Últimas transações (para atividades recentes - Dashboard)
    @Query("SELECT t FROM FinancialTransaction t WHERE t.church.id = :churchId ORDER BY t.createdAt DESC")
    List<FinancialTransaction> findRecentTransactions(@Param("churchId") UUID churchId, Pageable pageable);

    // ==================== AGREGAÇÕES (SOMAS) ====================

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM FinancialTransaction t " +
           "WHERE t.church.id = :churchId AND t.type = :type " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate)")
    BigDecimal sumByTypeAndPeriod(
            @Param("churchId") UUID churchId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(t) FROM FinancialTransaction t " +
           "WHERE t.church.id = :churchId AND t.type = :type " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate)")
    long countByTypeAndPeriod(
            @Param("churchId") UUID churchId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // Soma total (sem filtro de período) por tipo
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM FinancialTransaction t " +
           "WHERE t.church.id = :churchId AND t.type = :type")
    BigDecimal sumByType(@Param("churchId") UUID churchId, @Param("type") TransactionType type);

    // ==================== AGRUPAMENTO POR CATEGORIA ====================

    @Query("SELECT c.id, c.name, c.color, COALESCE(SUM(t.amount), 0), COUNT(t) " +
           "FROM FinancialTransaction t LEFT JOIN t.category c " +
           "WHERE t.church.id = :churchId AND t.type = :type " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate) " +
           "GROUP BY c.id, c.name, c.color " +
           "ORDER BY SUM(t.amount) DESC")
    List<Object[]> sumGroupedByCategory(
            @Param("churchId") UUID churchId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // ==================== AGRUPAMENTO POR MÉTODO DE PAGAMENTO ====================

    @Query("SELECT t.paymentMethod, t.type, COALESCE(SUM(t.amount), 0), COUNT(t) " +
           "FROM FinancialTransaction t " +
           "WHERE t.church.id = :churchId " +
           "AND (:startDate IS NULL OR t.referenceDate >= :startDate) " +
           "AND (:endDate IS NULL OR t.referenceDate <= :endDate) " +
           "GROUP BY t.paymentMethod, t.type")
    List<Object[]> sumGroupedByPaymentMethod(
            @Param("churchId") UUID churchId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // ==================== EVOLUÇÃO MENSAL ====================

    @Query("SELECT YEAR(t.referenceDate), MONTH(t.referenceDate), t.type, COALESCE(SUM(t.amount), 0) " +
           "FROM FinancialTransaction t " +
           "WHERE t.church.id = :churchId AND t.referenceDate >= :startDate " +
           "GROUP BY YEAR(t.referenceDate), MONTH(t.referenceDate), t.type " +
           "ORDER BY YEAR(t.referenceDate), MONTH(t.referenceDate)")
    List<Object[]> sumGroupedByMonth(
            @Param("churchId") UUID churchId,
            @Param("startDate") LocalDate startDate);
}
