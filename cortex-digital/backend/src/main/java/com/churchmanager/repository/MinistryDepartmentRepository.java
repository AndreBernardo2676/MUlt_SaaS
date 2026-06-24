package com.churchmanager.repository;

import com.churchmanager.entity.MinistryDepartment;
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
public interface MinistryDepartmentRepository extends JpaRepository<MinistryDepartment, UUID> {

    Optional<MinistryDepartment> findByIdAndTenantId(UUID id, UUID tenantId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT md FROM MinistryDepartment md
        WHERE md.tenant.id = :tenantId
          AND (:isActive IS NULL OR md.isActive = :isActive)
          AND (:search IS NULL OR (
              LOWER(md.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(md.description) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<MinistryDepartment> findAllByTenantIdWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Validação de nome único ====================

    boolean existsByTenantIdAndNameIgnoreCase(UUID tenantId, String name);

    @Query("""
        SELECT COUNT(md) > 0 FROM MinistryDepartment md
        WHERE md.tenant.id = :tenantId
          AND LOWER(md.name) = LOWER(:name)
          AND md.id <> :excludeId
    """)
    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(
            @Param("tenantId") UUID tenantId,
            @Param("name") String name,
            @Param("excludeId") UUID excludeId);

    // ==================== Contagens para estatísticas ====================

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndIsActive(UUID tenantId, Boolean isActive);

    long countByTenantIdAndLeaderIsNull(UUID tenantId);

    // ==================== Listagem completa (para stats) ====================

    List<MinistryDepartment> findAllByTenantId(UUID tenantId);
}
