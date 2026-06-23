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

    Optional<SmallGroup> findByIdAndChurchId(UUID id, UUID churchId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT sg FROM SmallGroup sg
        WHERE sg.church.id = :churchId
          AND (:status IS NULL OR sg.status = :status)
          AND (:meetingDay IS NULL OR LOWER(sg.meetingDay) = LOWER(:meetingDay))
          AND (:withoutLeader = false OR sg.leader IS NULL)
          AND (:search IS NULL OR (
              LOWER(sg.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(sg.description) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<SmallGroup> findAllByChurchIdWithFilters(
            @Param("churchId") UUID churchId,
            @Param("status") String status,
            @Param("meetingDay") String meetingDay,
            @Param("withoutLeader") boolean withoutLeader,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Grupos sem líder ====================

    List<SmallGroup> findByChurchIdAndLeaderIsNullOrderByNameAsc(UUID churchId);

    // ==================== Validação de nome único ====================

    boolean existsByChurchIdAndNameIgnoreCase(UUID churchId, String name);

    @Query("""
        SELECT COUNT(sg) > 0 FROM SmallGroup sg
        WHERE sg.church.id = :churchId
          AND LOWER(sg.name) = LOWER(:name)
          AND sg.id <> :excludeId
    """)
    boolean existsByChurchIdAndNameIgnoreCaseAndIdNot(
            @Param("churchId") UUID churchId,
            @Param("name") String name,
            @Param("excludeId") UUID excludeId);

    // ==================== Contagens para estatísticas ====================

    long countByChurchId(UUID churchId);

    long countByChurchIdAndStatus(UUID churchId, String status);

    long countByChurchIdAndLeaderIsNull(UUID churchId);

    @Query("SELECT sg.status, COUNT(sg) FROM SmallGroup sg WHERE sg.church.id = :churchId GROUP BY sg.status ORDER BY COUNT(sg) DESC")
    List<Object[]> countGroupedByStatus(@Param("churchId") UUID churchId);
}
