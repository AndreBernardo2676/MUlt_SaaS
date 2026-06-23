package com.churchmanager.repository;

import com.churchmanager.entity.MinistrySchedule;
import com.churchmanager.entity.enums.ScheduleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MinistryScheduleRepository extends JpaRepository<MinistrySchedule, UUID> {

    Optional<MinistrySchedule> findByIdAndChurchId(UUID id, UUID churchId);

    // ==================== Listagem com filtros ====================

    @Query("""
        SELECT ms FROM MinistrySchedule ms
        LEFT JOIN FETCH ms.department d
        LEFT JOIN FETCH ms.member m
        LEFT JOIN FETCH ms.event e
        WHERE ms.church.id = :churchId
          AND (:departmentId IS NULL OR ms.department.id = :departmentId)
          AND (:memberId IS NULL OR ms.member.id = :memberId)
          AND (:status IS NULL OR ms.status = :status)
          AND (:startDate IS NULL OR ms.scheduledDate >= :startDate)
          AND (:endDate IS NULL OR ms.scheduledDate <= :endDate)
          AND (:search IS NULL OR (
              LOWER(ms.role) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(ms.notes) LIKE LOWER(CONCAT('%', :search, '%'))
          ))
    """)
    Page<MinistrySchedule> findAllByChurchIdWithFilters(
            @Param("churchId") UUID churchId,
            @Param("departmentId") UUID departmentId,
            @Param("memberId") UUID memberId,
            @Param("status") ScheduleStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("search") String search,
            Pageable pageable);

    // ==================== Escalas próximas ====================

    @Query("""
        SELECT ms FROM MinistrySchedule ms
        LEFT JOIN FETCH ms.department d
        LEFT JOIN FETCH ms.member m
        WHERE ms.church.id = :churchId
          AND ms.scheduledDate >= :today
          AND ms.status <> 'ABSENT'
        ORDER BY ms.scheduledDate ASC
    """)
    Page<MinistrySchedule> findUpcoming(
            @Param("churchId") UUID churchId,
            @Param("today") LocalDate today,
            Pageable pageable);

    // ==================== Escalas por membro ====================

    @Query("""
        SELECT ms FROM MinistrySchedule ms
        LEFT JOIN FETCH ms.department d
        LEFT JOIN FETCH ms.member m
        WHERE ms.church.id = :churchId
          AND ms.member.id = :memberId
        ORDER BY ms.scheduledDate DESC
    """)
    Page<MinistrySchedule> findByMemberId(
            @Param("churchId") UUID churchId,
            @Param("memberId") UUID memberId,
            Pageable pageable);

    // ==================== Escalas por período ====================

    @Query("""
        SELECT ms FROM MinistrySchedule ms
        LEFT JOIN FETCH ms.department d
        LEFT JOIN FETCH ms.member m
        WHERE ms.church.id = :churchId
          AND ms.scheduledDate >= :startDate
          AND ms.scheduledDate <= :endDate
        ORDER BY ms.scheduledDate ASC
    """)
    List<MinistrySchedule> findByDateRange(
            @Param("churchId") UUID churchId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // ==================== Contagens ====================

    long countByChurchId(UUID churchId);

    @Query("SELECT COUNT(ms) FROM MinistrySchedule ms WHERE ms.church.id = :churchId AND ms.scheduledDate >= :today")
    long countUpcoming(@Param("churchId") UUID churchId, @Param("today") LocalDate today);

    @Query("SELECT ms.department.id, COUNT(ms) FROM MinistrySchedule ms " +
           "WHERE ms.church.id = :churchId GROUP BY ms.department.id")
    List<Object[]> countSchedulesGroupedByDepartment(@Param("churchId") UUID churchId);

    // ==================== Verificar duplicação ====================

    boolean existsByChurchIdAndDepartmentIdAndMemberIdAndScheduledDate(
            UUID churchId, UUID departmentId, UUID memberId, LocalDate scheduledDate);
}
