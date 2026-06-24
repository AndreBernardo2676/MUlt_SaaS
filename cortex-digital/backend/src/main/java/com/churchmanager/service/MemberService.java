package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.member.*;
import com.churchmanager.entity.Customer;
import com.churchmanager.entity.SmallGroup;
import com.churchmanager.entity.SmallGroupMember;
import com.churchmanager.entity.enums.*;
import com.churchmanager.exception.*;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.SmallGroupMemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final SmallGroupMemberRepository smallGroupMemberRepository;
    private final FileStorageService fileStorageService;

    // ==================== CRUD ====================

    @Transactional
    public MemberResponseDTO createMember(MemberRequestDTO request, UUID tenantId) {
        log.info("Criando membro: {} para igreja: {}", request.getFullName(), tenantId);

        // Validar duplicidade por email
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            memberRepository.findByEmailAndTenantId(request.getEmail(), tenantId)
                    .ifPresent(m -> { throw new DuplicateMemberException("email", request.getEmail()); });
        }

        // Validar duplicidade por CPF
        if (request.getCpf() != null && !request.getCpf().isBlank()) {
            memberRepository.findByCpfAndTenantId(request.getCpf(), tenantId)
                    .ifPresent(m -> { throw new DuplicateMemberException("CPF", request.getCpf()); });
        }

        Customer member = mapToEntity(request, tenantId);
        member = memberRepository.save(member);

        log.info("Membro criado com sucesso: {}", member.getId());
        return mapToResponseDTO(member, Collections.emptyList());
    }

    @Transactional(readOnly = true)
    public MemberResponseDTO getMember(UUID memberId, UUID tenantId) {
        Customer member = findMemberOrThrow(memberId, tenantId);
        List<SmallGroupMember> groups = smallGroupMemberRepository.findActiveByMemberId(memberId);
        return mapToResponseDTO(member, groups);
    }

    @Transactional
    public MemberResponseDTO updateMember(UUID memberId, MemberRequestDTO request, UUID tenantId) {
        Customer member = findMemberOrThrow(memberId, tenantId);

        // Validar duplicidade de email (excluindo o próprio membro)
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            memberRepository.findByEmailAndTenantId(request.getEmail(), tenantId)
                    .filter(m -> !m.getId().equals(memberId))
                    .ifPresent(m -> { throw new DuplicateMemberException("email", request.getEmail()); });
        }

        // Validar duplicidade de CPF (excluindo o próprio membro)
        if (request.getCpf() != null && !request.getCpf().isBlank()) {
            memberRepository.findByCpfAndTenantId(request.getCpf(), tenantId)
                    .filter(m -> !m.getId().equals(memberId))
                    .ifPresent(m -> { throw new DuplicateMemberException("CPF", request.getCpf()); });
        }

        updateEntity(member, request);
        member = memberRepository.save(member);

        List<SmallGroupMember> groups = smallGroupMemberRepository.findActiveByMemberId(memberId);
        log.info("Membro atualizado: {}", memberId);
        return mapToResponseDTO(member, groups);
    }

    @Transactional
    public void deleteMember(UUID memberId, UUID tenantId) {
        Customer member = findMemberOrThrow(memberId, tenantId);
        member.setStatus(MemberStatus.INACTIVE);
        memberRepository.save(member);
        log.info("Membro desativado (soft delete): {}", memberId);
    }

    // ==================== LISTAGEM COM FILTROS ====================

    @Transactional(readOnly = true)
    public PageResponse<MemberListResponseDTO> listMembers(MemberFilterDTO filter, UUID tenantId, int page, int size) {
        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        MemberType type = parseEnum(MemberType.class, filter.getMemberType());
        MemberStatus status = parseEnum(MemberStatus.class, filter.getStatus());
        MaritalStatus maritalStatus = parseEnum(MaritalStatus.class, filter.getMaritalStatus());
        String search = (filter.getSearch() != null && !filter.getSearch().isBlank()) ? filter.getSearch() : null;

        Page<Customer> membersPage = memberRepository.findAllByTenantIdWithFilters(
                tenantId, type, status, maritalStatus, search, pageable);

        List<MemberListResponseDTO> content = membersPage.getContent().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());

        return PageResponse.<MemberListResponseDTO>builder()
                .content(content)
                .page(membersPage.getNumber())
                .size(membersPage.getSize())
                .totalElements(membersPage.getTotalElements())
                .totalPages(membersPage.getTotalPages())
                .first(membersPage.isFirst())
                .last(membersPage.isLast())
                .build();
    }

    // ==================== ESTATÍSTICAS ====================

    @Transactional(readOnly = true)
    public MemberStatisticsDTO getStatistics(UUID tenantId) {
        long total = memberRepository.countByTenantId(tenantId);
        long active = memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.ACTIVE);
        long inactive = memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.INACTIVE);
        long visitors = memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.VISITOR);
        long congregants = memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.CONGREGANT);
        long fullMembers = memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.MEMBER);
        long withBaptism = memberRepository.countByTenantIdAndBaptismDateIsNotNull(tenantId);

        int currentMonth = LocalDate.now().getMonthValue();
        long birthdaysThisMonth = memberRepository.countBirthdaysByMonth(tenantId, currentMonth);

        // Membros sem grupo = total ativos - membros com grupo
        long membersWithGroup = smallGroupMemberRepository.countMembersWithGroup(tenantId);
        long withoutGroup = active - membersWithGroup;
        if (withoutGroup < 0) withoutGroup = 0;

        // Contagem por tipo
        List<MemberStatisticsDTO.TypeCount> byType = memberRepository.countByTenantIdGroupByType(tenantId)
                .stream()
                .map(row -> MemberStatisticsDTO.TypeCount.builder()
                        .type(((MemberType) row[0]).getValue())
                        .count((Long) row[1])
                        .build())
                .collect(Collectors.toList());

        // Contagem por estado civil
        List<MemberStatisticsDTO.TypeCount> byMaritalStatus = memberRepository.countByTenantIdGroupByMaritalStatus(tenantId)
                .stream()
                .map(row -> MemberStatisticsDTO.TypeCount.builder()
                        .type(((MaritalStatus) row[0]).getValue())
                        .count((Long) row[1])
                        .build())
                .collect(Collectors.toList());

        return MemberStatisticsDTO.builder()
                .totalMembers(total)
                .activeMembers(active)
                .inactiveMembers(inactive)
                .visitors(visitors)
                .congregants(congregants)
                .fullMembers(fullMembers)
                .membersWithBaptism(withBaptism)
                .membersWithoutGroup(withoutGroup)
                .birthdaysThisMonth(birthdaysThisMonth)
                .byType(byType)
                .byMaritalStatus(byMaritalStatus)
                .build();
    }

    // ==================== ANIVERSARIANTES ====================

    @Transactional(readOnly = true)
    public List<MemberListResponseDTO> getBirthdays(UUID tenantId, int month) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Mês inválido. Informe um valor entre 1 e 12.");
        }
        return memberRepository.findBirthdaysByMonth(tenantId, month).stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());
    }

    // ==================== UPLOAD DE FOTO ====================

    @Transactional
    public MemberResponseDTO uploadPhoto(UUID memberId, UUID tenantId, MultipartFile file) {
        Customer member = findMemberOrThrow(memberId, tenantId);

        // Deletar foto anterior se existir
        if (member.getPhotoUrl() != null && !member.getPhotoUrl().isBlank()) {
            fileStorageService.deleteFile(member.getPhotoUrl());
        }

        String photoUrl = fileStorageService.storeFile(file);
        member.setPhotoUrl(photoUrl);
        member = memberRepository.save(member);

        List<SmallGroupMember> groups = smallGroupMemberRepository.findActiveByMemberId(memberId);
        log.info("Foto atualizada para membro: {}", memberId);
        return mapToResponseDTO(member, groups);
    }

    // ==================== ATUALIZAR STATUS ====================

    @Transactional
    public MemberResponseDTO updateStatus(UUID memberId, UUID tenantId, MemberStatusUpdateDTO request) {
        Customer member = findMemberOrThrow(memberId, tenantId);

        MemberStatus newStatus = parseEnum(MemberStatus.class, request.getStatus());
        if (newStatus == null) {
            throw new InvalidMemberStatusException(request.getStatus());
        }

        member.setStatus(newStatus);
        member = memberRepository.save(member);

        List<SmallGroupMember> groups = smallGroupMemberRepository.findActiveByMemberId(memberId);
        log.info("Status do membro {} atualizado para: {}", memberId, newStatus);
        return mapToResponseDTO(member, groups);
    }

    // ==================== HELPERS ====================

    private Customer findMemberOrThrow(UUID memberId, UUID tenantId) {
        return memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));
    }

    private Customer mapToEntity(MemberRequestDTO dto, UUID tenantId) {
        Customer.CustomerBuilder builder = Customer.builder();

        // Church precisa ser uma referência com apenas o id
        com.churchmanager.entity.Tenant church = new com.churchmanager.entity.Tenant();
        church.setId(tenantId);

        builder.tenant(church)
               .fullName(dto.getFullName())
               .cpf(dto.getCpf() != null ? dto.getCpf() : "")
               .phone(dto.getPhone() != null ? dto.getPhone() : "")
               .whatsapp(dto.getWhatsapp() != null ? dto.getWhatsapp() : "")
               .email(dto.getEmail() != null ? dto.getEmail() : "")
               .address(dto.getAddress() != null ? dto.getAddress() : "")
               .city(dto.getCity() != null ? dto.getCity() : "")
               .state(dto.getState() != null ? dto.getState() : "")
               .zipCode(dto.getZipCode() != null ? dto.getZipCode() : "")
               .birthDate(dto.getBirthDate())
               .baptismDate(dto.getBaptismDate())
               .ministryRole(dto.getMinistryRole() != null ? dto.getMinistryRole() : "")
               .notes(dto.getNotes() != null ? dto.getNotes() : "")
               .customData(dto.getCustomData() != null ? new java.util.HashMap<>(dto.getCustomData()) : new java.util.HashMap<>());

        // Parse enums
        MaritalStatus ms = parseEnum(MaritalStatus.class, dto.getMaritalStatus());
        if (ms != null) builder.maritalStatus(ms);

        MemberType mt = parseEnum(MemberType.class, dto.getMemberType());
        if (mt != null) builder.memberType(mt);

        MemberStatus st = parseEnum(MemberStatus.class, dto.getStatus());
        if (st != null) builder.status(st);

        return builder.build();
    }

    private void updateEntity(Customer member, MemberRequestDTO dto) {
        member.setFullName(dto.getFullName());
        if (dto.getCpf() != null) member.setCpf(dto.getCpf());
        if (dto.getPhone() != null) member.setPhone(dto.getPhone());
        if (dto.getWhatsapp() != null) member.setWhatsapp(dto.getWhatsapp());
        if (dto.getEmail() != null) member.setEmail(dto.getEmail());
        if (dto.getAddress() != null) member.setAddress(dto.getAddress());
        if (dto.getCity() != null) member.setCity(dto.getCity());
        if (dto.getState() != null) member.setState(dto.getState());
        if (dto.getZipCode() != null) member.setZipCode(dto.getZipCode());
        if (dto.getBirthDate() != null) member.setBirthDate(dto.getBirthDate());
        if (dto.getBaptismDate() != null) member.setBaptismDate(dto.getBaptismDate());
        if (dto.getMinistryRole() != null) member.setMinistryRole(dto.getMinistryRole());
        if (dto.getNotes() != null) member.setNotes(dto.getNotes());
        if (dto.getCustomData() != null) member.setCustomData(new java.util.HashMap<>(dto.getCustomData()));

        MaritalStatus ms = parseEnum(MaritalStatus.class, dto.getMaritalStatus());
        if (ms != null) member.setMaritalStatus(ms);

        MemberType mt = parseEnum(MemberType.class, dto.getMemberType());
        if (mt != null) member.setMemberType(mt);

        MemberStatus st = parseEnum(MemberStatus.class, dto.getStatus());
        if (st != null) member.setStatus(st);
    }

    private MemberResponseDTO mapToResponseDTO(Customer member, List<SmallGroupMember> groupMemberships) {
        List<MemberResponseDTO.SmallGroupInfo> groups = groupMemberships.stream()
                .map(sgm -> {
                    SmallGroup sg = sgm.getSmallGroup();
                    String role = "member";
                    if (sg.getLeader() != null && sg.getLeader().getId().equals(member.getId())) {
                        role = "leader";
                    } else if (sg.getCoLeader() != null && sg.getCoLeader().getId().equals(member.getId())) {
                        role = "co_leader";
                    }
                    return MemberResponseDTO.SmallGroupInfo.builder()
                            .id(sg.getId())
                            .name(sg.getName())
                            .role(role)
                            .joinedAt(sgm.getJoinedAt())
                            .build();
                })
                .collect(Collectors.toList());

        return MemberResponseDTO.builder()
                .id(member.getId())
                .fullName(member.getFullName())
                .cpf(member.getCpf())
                .phone(member.getPhone())
                .whatsapp(member.getWhatsapp())
                .email(member.getEmail())
                .address(member.getAddress())
                .city(member.getCity())
                .state(member.getState())
                .zipCode(member.getZipCode())
                .birthDate(member.getBirthDate())
                .age(calculateAge(member.getBirthDate()))
                .maritalStatus(member.getMaritalStatus() != null ? member.getMaritalStatus().getValue() : null)
                .baptismDate(member.getBaptismDate())
                .ministryRole(member.getMinistryRole())
                .memberType(member.getMemberType().getValue())
                .status(member.getStatus().getValue())
                .notes(member.getNotes())
                .photoUrl(member.getPhotoUrl())
                .customData(member.getCustomData() != null ? new java.util.HashMap<>(member.getCustomData()) : new java.util.HashMap<>())
                .tenantId(member.getTenant().getId())
                .smallGroups(groups)
                .createdAt(member.getCreatedAt())
                .updatedAt(member.getUpdatedAt())
                .build();
    }

    private MemberListResponseDTO mapToListDTO(Customer member) {
        return MemberListResponseDTO.builder()
                .id(member.getId())
                .fullName(member.getFullName())
                .phone(member.getPhone())
                .email(member.getEmail())
                .memberType(member.getMemberType().getValue())
                .status(member.getStatus().getValue())
                .ministryRole(member.getMinistryRole())
                .baptismDate(member.getBaptismDate())
                .photoUrl(member.getPhotoUrl())
                .age(calculateAge(member.getBirthDate()))
                .createdAt(member.getCreatedAt())
                .build();
    }

    private Integer calculateAge(LocalDate birthDate) {
        if (birthDate == null) return null;
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private Sort buildSort(MemberFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "fullName";

        // Mapear campos válidos para ordenação
        Map<String, String> validFields = Map.of(
                "fullName", "fullName",
                "name", "fullName",
                "email", "email",
                "memberType", "memberType",
                "status", "status",
                "createdAt", "createdAt",
                "birthDate", "birthDate"
        );

        String field = validFields.getOrDefault(sortBy, "fullName");
        Sort.Direction direction = "desc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        return Sort.by(direction, field);
    }

    @SuppressWarnings("unchecked")
    private <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(enumClass, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
