package com.churchmanager.repository;

import com.churchmanager.entity.Member;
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
public interface MemberRepository extends JpaRepository<Member, UUID> {

    @Query("SELECT m FROM Member m WHERE m.church.id = :churchId " +
           "AND (:type IS NULL OR m.memberType = :type) " +
           "AND (:status IS NULL OR m.status = :status) " +
           "AND (:maritalStatus IS NULL OR m.maritalStatus = :maritalStatus) " +
           "AND (:search IS NULL OR LOWER(m.fullName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(m.email) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR m.phone LIKE CONCAT('%', :search, '%'))")
    Page<Member> findAllByChurchIdWithFilters(
        @Param("churchId") UUID churchId,
        @Param("type") MemberType type,
        @Param("status") MemberStatus status,
        @Param("maritalStatus") MaritalStatus maritalStatus,
        @Param("search") String search,
        Pageable pageable
    );

    Optional<Member> findByIdAndChurchId(UUID id, UUID churchId);

    Optional<Member> findByEmailAndChurchId(String email, UUID churchId);

    Optional<Member> findByCpfAndChurchId(String cpf, UUID churchId);

    long countByChurchId(UUID churchId);

    long countByChurchIdAndStatus(UUID churchId, MemberStatus status);

    long countByChurchIdAndMemberType(UUID churchId, MemberType type);

    long countByChurchIdAndMaritalStatus(UUID churchId, MaritalStatus maritalStatus);

    long countByChurchIdAndBaptismDateIsNotNull(UUID churchId);

    // Aniversariantes do mês
    @Query("SELECT m FROM Member m WHERE m.church.id = :churchId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.birthDate IS NOT NULL " +
           "AND MONTH(m.birthDate) = :month " +
           "ORDER BY DAY(m.birthDate)")
    List<Member> findBirthdaysByMonth(@Param("churchId") UUID churchId, @Param("month") int month);

    // Contagem de aniversariantes do mês
    @Query("SELECT COUNT(m) FROM Member m WHERE m.church.id = :churchId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.birthDate IS NOT NULL " +
           "AND MONTH(m.birthDate) = :month")
    long countBirthdaysByMonth(@Param("churchId") UUID churchId, @Param("month") int month);

    // Membros sem grupo (NOT IN subquery)
    @Query("SELECT m FROM Member m WHERE m.church.id = :churchId " +
           "AND m.status = 'ACTIVE' " +
           "AND m.id NOT IN (SELECT sgm.member.id FROM SmallGroupMember sgm WHERE sgm.isActive = true) " +
           "ORDER BY m.fullName")
    List<Member> findMembersWithoutGroup(@Param("churchId") UUID churchId);

    // Novos membros cadastrados no período (para Dashboard)
    @Query("SELECT COUNT(m) FROM Member m WHERE m.church.id = :churchId " +
           "AND m.createdAt >= :startDate AND m.createdAt <= :endDate")
    long countNewMembersByPeriod(@Param("churchId") UUID churchId,
                                 @Param("startDate") java.time.LocalDateTime startDate,
                                 @Param("endDate") java.time.LocalDateTime endDate);

    // Evolução mensal de membros cadastrados (para gráficos Dashboard)
    @Query("SELECT YEAR(m.createdAt), MONTH(m.createdAt), COUNT(m) FROM Member m " +
           "WHERE m.church.id = :churchId AND m.createdAt >= :startDate " +
           "GROUP BY YEAR(m.createdAt), MONTH(m.createdAt) " +
           "ORDER BY YEAR(m.createdAt), MONTH(m.createdAt)")
    List<Object[]> countNewMembersGroupedByMonth(@Param("churchId") UUID churchId,
                                                  @Param("startDate") java.time.LocalDateTime startDate);

    // Últimos membros cadastrados (para atividades recentes)
    @Query("SELECT m FROM Member m WHERE m.church.id = :churchId ORDER BY m.createdAt DESC")
    List<Member> findRecentMembers(@Param("churchId") UUID churchId, Pageable pageable);

    // Contagem por tipo (para estatísticas)
    @Query("SELECT m.memberType, COUNT(m) FROM Member m " +
           "WHERE m.church.id = :churchId GROUP BY m.memberType")
    List<Object[]> countByChurchIdGroupByType(@Param("churchId") UUID churchId);

    // Contagem por estado civil (para estatísticas)
    @Query("SELECT m.maritalStatus, COUNT(m) FROM Member m " +
           "WHERE m.church.id = :churchId GROUP BY m.maritalStatus")
    List<Object[]> countByChurchIdGroupByMaritalStatus(@Param("churchId") UUID churchId);
}
