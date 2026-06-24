package com.churchmanager.security;

import com.churchmanager.entity.UserProfile;
import com.churchmanager.entity.enums.BusinessType;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

/**
 * Spring Security principal estendido para suportar Multi-Tenant Multi-Nicho.
 *
 * Mantém compatibilidade retroativa expondo {@link #getChurchId()} como alias
 * deprecated de {@link #getTenantId()}.
 */
@Getter
public class CustomUserDetails implements UserDetails {

    private final UUID id;
    private final String email;
    private final String password;
    private final String fullName;
    private final String role;
    private final UUID tenantId;
    private final BusinessType businessType;
    private final boolean active;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(UserProfile profile) {
        this.id = profile.getId();
        this.email = profile.getEmail();
        this.password = profile.getPassword();
        this.fullName = profile.getFullName();
        this.role = profile.getRole().getValue();
        this.tenantId = profile.getTenant().getId();
        this.businessType = profile.getTenant().getBusinessType();
        this.active = profile.getIsActive();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + profile.getRole().name()));
    }

    /**
     * @deprecated · use {@link #getTenantId()}. Mantido por retrocompatibilidade.
     */
    @Deprecated(since = "Cortex Digital v1.0")
    public UUID getChurchId() {
        return tenantId;
    }

    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return active; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return active; }
}
