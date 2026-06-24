package com.churchmanager.repository;

import com.churchmanager.entity.UserProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM UserProfile u WHERE u.tenant.id = :tenantId")
    Page<UserProfile> findAllByTenantId(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("SELECT u FROM UserProfile u WHERE u.tenant.id = :tenantId AND u.id = :id")
    Optional<UserProfile> findByIdAndTenantId(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(u) FROM UserProfile u WHERE u.tenant.id = :tenantId")
    long countByTenantId(@Param("tenantId") UUID tenantId);

    @Query("""
        SELECT u
        FROM UserProfile u
        LEFT JOIN FETCH u.tenant
        WHERE u.id = :id
    """)
    Optional<UserProfile> findByIdWithTenant(@Param("id") UUID id);
}