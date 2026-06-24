package com.churchmanager.repository;

import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.enums.BusinessType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository do Tenant (anteriormente ChurchRepository).
 * Mantém-se o alias ChurchRepository deprecated para evitar quebrar imports legacy.
 */
@Repository
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Tenant> findByBusinessType(BusinessType businessType);
}
