package com.churchmanager.repository;

import com.churchmanager.entity.MinistryDepartmentMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MinistryDepartmentMemberRepository extends JpaRepository<MinistryDepartmentMember, UUID> {

    @Query("SELECT mdm FROM MinistryDepartmentMember mdm " +
           "JOIN FETCH mdm.member m " +
           "WHERE mdm.department.id = :departmentId " +
           "ORDER BY m.fullName ASC")
    List<MinistryDepartmentMember> findAllByDepartmentId(@Param("departmentId") UUID departmentId);

    Optional<MinistryDepartmentMember> findByDepartmentIdAndMemberId(UUID departmentId, UUID memberId);

    boolean existsByDepartmentIdAndMemberId(UUID departmentId, UUID memberId);

    long countByDepartmentId(UUID departmentId);

    @Modifying
    void deleteByDepartmentId(UUID departmentId);

    // ==================== Estatísticas ====================

    @Query("SELECT COUNT(mdm) FROM MinistryDepartmentMember mdm " +
           "WHERE mdm.department.tenant.id = :tenantId")
    long countTotalMembersInDepartments(@Param("tenantId") UUID tenantId);

    @Query("SELECT mdm.department.id, COUNT(mdm) FROM MinistryDepartmentMember mdm " +
           "WHERE mdm.department.tenant.id = :tenantId " +
           "GROUP BY mdm.department.id")
    List<Object[]> countMembersGroupedByDepartment(@Param("tenantId") UUID tenantId);
}
