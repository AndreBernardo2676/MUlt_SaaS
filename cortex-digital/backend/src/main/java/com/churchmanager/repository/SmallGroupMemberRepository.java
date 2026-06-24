package com.churchmanager.repository;

import com.churchmanager.entity.SmallGroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmallGroupMemberRepository extends JpaRepository<SmallGroupMember, UUID> {

    @Query("SELECT sgm FROM SmallGroupMember sgm " +
           "JOIN FETCH sgm.smallGroup sg " +
           "WHERE sgm.member.id = :memberId AND sgm.isActive = true")
    List<SmallGroupMember> findActiveByMemberId(@Param("memberId") UUID memberId);

    @Query("SELECT sgm FROM SmallGroupMember sgm " +
           "JOIN FETCH sgm.smallGroup sg " +
           "WHERE sgm.member.id IN :memberIds AND sgm.isActive = true")
    List<SmallGroupMember> findActiveByMemberIdIn(@Param("memberIds") List<UUID> memberIds);

    @Query("SELECT COUNT(DISTINCT m.id) FROM SmallGroupMember sgm " +
           "JOIN sgm.member m " +
           "WHERE m.tenant.id = :tenantId AND sgm.isActive = true")
    long countMembersWithGroup(@Param("tenantId") UUID tenantId);

    // ==================== Membros de um grupo ====================

    @Query("SELECT sgm FROM SmallGroupMember sgm " +
           "JOIN FETCH sgm.member m " +
           "WHERE sgm.smallGroup.id = :groupId " +
           "ORDER BY m.fullName ASC")
    List<SmallGroupMember> findAllBySmallGroupId(@Param("groupId") UUID groupId);

    Optional<SmallGroupMember> findBySmallGroupIdAndMemberId(UUID smallGroupId, UUID memberId);

    boolean existsBySmallGroupIdAndMemberId(UUID smallGroupId, UUID memberId);

    long countBySmallGroupId(UUID smallGroupId);

    @Modifying
    void deleteBySmallGroupId(UUID smallGroupId);

    // ==================== Estatísticas ====================

    @Query("SELECT COUNT(sgm) FROM SmallGroupMember sgm WHERE sgm.smallGroup.tenant.id = :tenantId")
    long countTotalMembersInGroups(@Param("tenantId") UUID tenantId);
}
