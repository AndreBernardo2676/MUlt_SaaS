package com.churchmanager.repository;

import com.churchmanager.entity.Customer;
import com.churchmanager.entity.enums.MaritalStatus;
import com.churchmanager.entity.enums.MemberStatus;
import com.churchmanager.entity.enums.MemberType;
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
public interface MemberRepository extends JpaRepository<Customer, UUID> {

    @Query("SELECT m FROM Customer m WHERE m.tenant.id = :tenantId " +
           "AND (:type IS NULL OR m.memberType = :type) " +
           "AND (:status IS NULL OR m.status = :status) " +
           "AND (:maritalStatus IS NULL OR m.maritalStatus = :maritalStatus) " +
           "AND (:search IS NULL OR LOWER(m.fullName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(m.email) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR m.phone LIKE CONCAT('%', :search, '%'))")
    Page<Customer> findAllByTenantIdWithFilters(
        @Param("tenantId") UUID tenantId,
        @Param("type") MemberType type,
        @Param("status") MemberStatus status,
        @Param("maritalStatus") MaritalStatus maritalStatus,
        @Param("search") String search,
        Pageable pageable
    );

    Optional<Customer> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Customer> findByEmailAndTenantId(String email, UUID tenantId);

    Optional<Customer> findByCpfAndTenantId(String cpf, UUID tenantId);

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, MemberStatus status);

    long countByTenantIdAndMemberType(UUID tenantId, MemberType type);

    long countByTenantIdAndMaritalStatus(UUID tenantId, MaritalStatus maritalStatus);

    long countByTenantIdAndBaptismDateIsNotNull(UUID tenantId);

    // Aniversariantes do mês
    @Query("SELECT m FROM Customer m WHERE m.tenant.id = :tenantId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.birthDate IS NOT NULL " +
           "AND MONTH(m.birthDate) = :month " +
           "ORDER BY DAY(m.birthDate)")
    List<Customer> findBirthdaysByMonth(@Param("tenantId") UUID tenantId, @Param("month") int month);

    // Contagem de aniversariantes do mês
    @Query("SELECT COUNT(m) FROM Customer m WHERE m.tenant.id = :tenantId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.birthDate IS NOT NULL " +
           "AND MONTH(m.birthDate) = :month")
    long countBirthdaysByMonth(@Param("tenantId") UUID tenantId, @Param("month") int month);

    // Membros sem grupo (NOT IN subquery)
    @Query("SELECT m FROM Customer m WHERE m.tenant.id = :tenantId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.id NOT IN (SELECT sgm.member.id FROM SmallGroupMember sgm WHERE sgm.isActive = true) " +
           "ORDER BY m.fullName")
    List<Customer> findMembersWithoutGroup(@Param("tenantId") UUID tenantId);

    // Novos membros cadastrados no período (para Dashboard)
    @Query("SELECT COUNT(m) FROM Customer m WHERE m.tenant.id = :tenantId " +
           "AND m.createdAt >= :startDate AND m.createdAt <= :endDate")
    long countNewMembersByPeriod(@Param("tenantId") UUID tenantId,
                                 @Param("startDate") java.time.LocalDateTime startDate,
                                 @Param("endDate") java.time.LocalDateTime endDate);

    // Evolução mensal de membros cadastrados (para gráficos Dashboard)
    @Query("SELECT YEAR(m.createdAt), MONTH(m.createdAt), COUNT(m) FROM Customer m " +
           "WHERE m.tenant.id = :tenantId AND m.createdAt >= :startDate " +
           "GROUP BY YEAR(m.createdAt), MONTH(m.createdAt) " +
           "ORDER BY YEAR(m.createdAt), MONTH(m.createdAt)")
    List<Object[]> countNewMembersGroupedByMonth(@Param("tenantId") UUID tenantId,
                                                  @Param("startDate") java.time.LocalDateTime startDate);

    // Últimos membros cadastrados (para atividades recentes)
    @Query("SELECT m FROM Customer m WHERE m.tenant.id = :tenantId ORDER BY m.createdAt DESC")
    List<Customer> findRecentMembers(@Param("tenantId") UUID tenantId, Pageable pageable);

    // Contagem por tipo (para estatísticas)
    @Query("SELECT m.memberType, COUNT(m) FROM Customer m " +
           "WHERE m.tenant.id = :tenantId GROUP BY m.memberType")
    List<Object[]> countByTenantIdGroupByType(@Param("tenantId") UUID tenantId);

    // Contagem por estado civil (para estatísticas)
    @Query("SELECT m.maritalStatus, COUNT(m) FROM Customer m " +
           "WHERE m.tenant.id = :tenantId GROUP BY m.maritalStatus")
    List<Object[]> countByTenantIdGroupByMaritalStatus(@Param("tenantId") UUID tenantId);
}
