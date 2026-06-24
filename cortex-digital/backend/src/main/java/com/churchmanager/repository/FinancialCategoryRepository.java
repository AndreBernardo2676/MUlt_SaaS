package com.churchmanager.repository;

import com.churchmanager.entity.FinancialCategory;
import com.churchmanager.entity.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FinancialCategoryRepository extends JpaRepository<FinancialCategory, UUID> {

    Optional<FinancialCategory> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("SELECT c FROM FinancialCategory c WHERE c.tenant.id = :tenantId " +
           "AND (:type IS NULL OR c.type = :type) " +
           "AND (:isActive IS NULL OR c.isActive = :isActive) " +
           "AND (:search IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<FinancialCategory> findAllByTenantIdWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("type") TransactionType type,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable);

    List<FinancialCategory> findByTenantIdAndTypeOrderByNameAsc(UUID tenantId, TransactionType type);

    List<FinancialCategory> findByTenantIdOrderByNameAsc(UUID tenantId);

    boolean existsByTenantIdAndNameIgnoreCaseAndType(UUID tenantId, String name, TransactionType type);

    long countByTenantId(UUID tenantId);
}
