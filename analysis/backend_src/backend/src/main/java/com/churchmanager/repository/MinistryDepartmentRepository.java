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

    Optional<MinistryDepartment> findByIdAndChurchId(UUID id, UUID churchId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT md FROM MinistryDepartment md
        WHERE md.church.id = :churchId
          AND (:isActive IS NULL OR md.isActive = :isActive)
          AND (:search IS NULL OR (
              LOWER(md.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(md.description) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<MinistryDepartment> findAllByChurchIdWithFilters(
            @Param("churchId") UUID churchId,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Validação de nome único ====================

    boolean existsByChurchIdAndNameIgnoreCase(UUID churchId, String name);

    @Query("""
        SELECT COUNT(md) > 0 FROM MinistryDepartment md
        WHERE md.church.id = :churchId
          AND LOWER(md.name) = LOWER(:name)
          AND md.id <> :excludeId
    """)
    boolean existsByChurchIdAndNameIgnoreCaseAndIdNot(
            @Param("churchId") UUID churchId,
            @Param("name") String name,
            @Param("excludeId") UUID excludeId);

    // ==================== Contagens para estatísticas ====================

    long countByChurchId(UUID churchId);

    long countByChurchIdAndIsActive(UUID churchId, Boolean isActive);

    long countByChurchIdAndLeaderIsNull(UUID churchId);

    // ==================== Listagem completa (para stats) ====================

    List<MinistryDepartment> findAllByChurchId(UUID churchId);
}
