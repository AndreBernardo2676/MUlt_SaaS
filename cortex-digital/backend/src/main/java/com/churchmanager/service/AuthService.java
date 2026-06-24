package com.churchmanager.service;

import com.churchmanager.dto.auth.*;
import com.churchmanager.dto.user.UserResponse;
import com.churchmanager.entity.*;
import com.churchmanager.entity.enums.UserRole;
import com.churchmanager.exception.*;
import com.churchmanager.repository.*;
import com.churchmanager.security.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserProfileRepository userProfileRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final FinancialCategoryService financialCategoryService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Validate password match
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("As senhas não conferem.");
        }

        // Check email uniqueness
        if (userProfileRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email já cadastrado.");
        }

        // Resolve tenant name (suporta tanto tenantName quanto churchName legado)
        String tenantName = request.getTenantName() != null && !request.getTenantName().isBlank()
                ? request.getTenantName() : request.getChurchName();
        if (tenantName == null || tenantName.isBlank()) {
            throw new BadRequestException("Nome do tenant é obrigatório.");
        }

        // Resolve businessType (default COMMERCIAL)
        com.churchmanager.entity.enums.BusinessType businessType =
                com.churchmanager.entity.enums.BusinessType.fromValue(request.getBusinessType());

        // Create tenant
        String slug = generateSlug(tenantName);
        Tenant tenant = Tenant.builder()
                .name(tenantName)
                .slug(slug)
                .businessType(businessType)
                .build();
        tenant = tenantRepository.save(tenant);

        // Create admin user
        UserProfile user = UserProfile.builder()
                .tenant(tenant)
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.ADMIN)
                .build();
        user = userProfileRepository.save(user);

        // Categorias financeiras padrão para o novo tenant
        financialCategoryService.createDefaultCategories(tenant.getId());

        log.info("Registered new tenant '{}' (businessType={}) with admin user '{}'",
                tenant.getName(), businessType, user.getEmail());

        // Generate tokens
        CustomUserDetails userDetails = new CustomUserDetails(user);
        String accessToken = tokenProvider.generateAccessToken(userDetails);
        String refreshToken = tokenProvider.generateRefreshToken(userDetails);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getAccessTokenExpiration())
                .user(mapToUserResponse(user))
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        String accessToken = tokenProvider.generateAccessToken(userDetails);
        String refreshToken = tokenProvider.generateRefreshToken(userDetails);

        UserProfile user = userProfileRepository.findByIdWithTenant(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userDetails.getId()));

        log.info("User '{}' logged in", user.getEmail());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getAccessTokenExpiration())
                .user(mapToUserResponse(user))
                .build();
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        if (!tokenProvider.validateToken(refreshToken)) {
            throw new UnauthorizedException("Refresh token inválido ou expirado.");
        }

        UUID userId = tokenProvider.getUserIdFromToken(refreshToken);
        CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserById(userId);

        String newAccessToken = tokenProvider.generateAccessToken(userDetails);
        String newRefreshToken = tokenProvider.generateRefreshToken(userDetails);

        UserProfile user = userProfileRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getAccessTokenExpiration())
                .user(mapToUserResponse(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        UserProfile user = userProfileRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));
        return mapToUserResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, ProfileUpdateRequest request) {
        UserProfile user = userProfileRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", "id", userId));

        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());

        user = userProfileRepository.save(user);
        return mapToUserResponse(user);
    }

    // ----------- Helpers -----------

    public static UserResponse mapToUserResponse(UserProfile user) {
        com.churchmanager.entity.Tenant tenant = user.getTenant();
        String btValue = (tenant != null && tenant.getBusinessType() != null)
                ? tenant.getBusinessType().getValue() : null;
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole().getValue())
                .isActive(user.getIsActive())
                // Tenant fields (canonical)
                .tenantId(tenant != null ? tenant.getId() : null)
                .tenantName(tenant != null ? tenant.getName() : null)
                .tenantSlug(tenant != null ? tenant.getSlug() : null)
                .tenantLogoUrl(tenant != null ? tenant.getLogoUrl() : null)
                .tenantPlan(tenant != null ? tenant.getPlan() : null)
                .businessType(btValue)
                // Deprecated aliases (retidos por 1 release)
                .churchId(tenant != null ? tenant.getId() : null)
                .churchName(tenant != null ? tenant.getName() : null)
                .churchPlan(tenant != null ? tenant.getPlan() : null)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    private String generateSlug(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("[\\p{InCombiningDiacriticalMarks}]", "");
        String slug = normalized.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("[\\s]+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");

        // Ensure uniqueness
        String baseSlug = slug;
        int counter = 1;
        while (tenantRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter++;
        }
        return slug;
    }
}
