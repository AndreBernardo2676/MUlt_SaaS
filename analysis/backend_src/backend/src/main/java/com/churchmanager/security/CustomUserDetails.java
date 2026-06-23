package com.churchmanager.security;

import com.churchmanager.entity.UserProfile;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

@Getter
public class CustomUserDetails implements UserDetails {

    private final UUID id;
    private final String email;
    private final String password;
    private final String fullName;
    private final String role;
    private final UUID churchId;
    private final boolean active;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(UserProfile profile) {
        this.id = profile.getId();
        this.email = profile.getEmail();
        this.password = profile.getPassword();
        this.fullName = profile.getFullName();
        this.role = profile.getRole().getValue();
        this.churchId = profile.getChurch().getId();
        this.active = profile.getIsActive();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + profile.getRole().name()));
    }

    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return active; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return active; }
}
