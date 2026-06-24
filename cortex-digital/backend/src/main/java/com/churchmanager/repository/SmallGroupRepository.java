package com.churchmanager.repository;

import com.churchmanager.entity.SmallGroup;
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
public interface SmallGroupRepository extends JpaRepository<SmallGroup, UUID> {

    Optional<SmallGroup> findByIdAndTenantId(UUID id, UUID tenantId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT sg FROM SmallGroup sg
        WHERE sg.tenant.id = :tenantId
          AND (:status IS NULL OR sg.status = :status)
          AND (:meetingDay IS NULL OR LOWER(sg.meetingDay) = LOWER(:meetingDay))
          AND (:withoutLeader = false OR sg.leader IS NULL)
          AND (:search IS NULL OR (
              LOWER(sg.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(sg.description) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<SmallGroup> findAllByTenantIdWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("status") String status,
            @Param("meetingDay") String meetingDay,
            @Param("withoutLeader") boolean withoutLeader,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Grupos sem líder ====================

    List<SmallGroup> findByTenantIdAndLeaderIsNullOrderByNameAsc(UUID tenantId);

    // ==================== Validação de nome único ====================

    boolean existsByTenantIdAndNameIgnoreCase(UUID tenantId, String name);

    @Query("""
        SELECT COUNT(sg) > 0 FROM SmallGroup sg
        WHERE sg.tenant.id = :tenantId
          AND LOWER(sg.name) = LOWER(:name)
          AND sg.id <> :excludeId
    """)
    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(
            @Param("tenantId") UUID tenantId,
            @Param("name") String name,
            @Param("excludeId") UUID excludeId);

    // ==================== Contagens para estatísticas ====================

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, String status);

    long countByTenantIdAndLeaderIsNull(UUID tenantId);

    @Query("SELECT sg.status, COUNT(sg) FROM SmallGroup sg WHERE sg.tenant.id = :tenantId GROUP BY sg.status ORDER BY COUNT(sg) DESC")
    List<Object[]> countGroupedByStatus(@Param("tenantId") UUID tenantId);
}
