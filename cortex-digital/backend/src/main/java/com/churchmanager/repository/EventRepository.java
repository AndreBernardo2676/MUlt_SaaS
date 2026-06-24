package com.churchmanager.repository;

import com.churchmanager.entity.Event;
import com.churchmanager.entity.enums.EventStatus;
import com.churchmanager.entity.enums.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EventRepository extends JpaRepository<Event, UUID> {

    Optional<Event> findByIdAndTenantId(UUID id, UUID tenantId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT e FROM Event e
        WHERE e.tenant.id = :tenantId
          AND (:eventType IS NULL OR e.eventType = :eventType)
          AND (:status IS NULL OR e.status = :status)
          AND (:startDate IS NULL OR e.startDatetime >= :startDate)
          AND (:endDate IS NULL OR e.startDatetime <= :endDate)
          AND (:search IS NULL OR (
              LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(e.location) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<Event> findAllByTenantIdWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("eventType") EventType eventType,
            @Param("status") EventStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Eventos futuros ====================

    @Query("""
        SELECT e FROM Event e
        WHERE e.tenant.id = :tenantId
          AND e.startDatetime >= :now
          AND e.status != 'CANCELLED'
        ORDER BY e.startDatetime ASC
    """)
    Page<Event> findUpcoming(
            @Param("tenantId") UUID tenantId,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    // ==================== Eventos passados ====================

    @Query("""
        SELECT e FROM Event e
        WHERE e.tenant.id = :tenantId
          AND (e.endDatetime < :now OR (e.endDatetime IS NULL AND e.startDatetime < :now))
        ORDER BY e.startDatetime DESC
    """)
    Page<Event> findPast(
            @Param("tenantId") UUID tenantId,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    // ==================== Contagens para estatísticas ====================

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, EventStatus status);

    @Query("SELECT COUNT(e) FROM Event e WHERE e.tenant.id = :tenantId AND e.startDatetime >= :now AND e.status != 'CANCELLED'")
    long countUpcoming(@Param("tenantId") UUID tenantId, @Param("now") LocalDateTime now);

    @Query("SELECT COUNT(e) FROM Event e WHERE e.tenant.id = :tenantId AND (e.endDatetime < :now OR (e.endDatetime IS NULL AND e.startDatetime < :now))")
    long countPast(@Param("tenantId") UUID tenantId, @Param("now") LocalDateTime now);

    // Eventos nos próximos N dias
    @Query("SELECT e FROM Event e WHERE e.tenant.id = :tenantId " +
           "AND e.startDatetime >= :now AND e.startDatetime <= :until " +
           "AND e.status <> 'CANCELLED' ORDER BY e.startDatetime ASC")
    List<Event> findEventsInRange(@Param("tenantId") UUID tenantId,
                                  @Param("now") LocalDateTime now,
                                  @Param("until") LocalDateTime until);

    // Por tipo
    @Query("SELECT e.eventType, COUNT(e) FROM Event e WHERE e.tenant.id = :tenantId GROUP BY e.eventType ORDER BY COUNT(e) DESC")
    List<Object[]> countGroupedByType(@Param("tenantId") UUID tenantId);

    // Por mês (usando YEAR/MONTH para H2)
    @Query("SELECT YEAR(e.startDatetime), MONTH(e.startDatetime), COUNT(e) FROM Event e WHERE e.tenant.id = :tenantId AND e.startDatetime >= :startDate GROUP BY YEAR(e.startDatetime), MONTH(e.startDatetime) ORDER BY YEAR(e.startDatetime), MONTH(e.startDatetime)")
    List<Object[]> countGroupedByMonth(@Param("tenantId") UUID tenantId, @Param("startDate") LocalDateTime startDate);
}
