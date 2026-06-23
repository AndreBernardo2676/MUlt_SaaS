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

    @Query("SELECT u FROM UserProfile u WHERE u.church.id = :churchId")
    Page<UserProfile> findAllByChurchId(@Param("churchId") UUID churchId, Pageable pageable);

    @Query("SELECT u FROM UserProfile u WHERE u.church.id = :churchId AND u.id = :id")
    Optional<UserProfile> findByIdAndChurchId(@Param("id") UUID id, @Param("churchId") UUID churchId);

    @Query("SELECT COUNT(u) FROM UserProfile u WHERE u.church.id = :churchId")
    long countByChurchId(@Param("churchId") UUID churchId);

    @Query("""
        SELECT u
        FROM UserProfile u
        LEFT JOIN FETCH u.church
        WHERE u.id = :id
    """)
    Optional<UserProfile> findByIdWithChurch(@Param("id") UUID id);
}