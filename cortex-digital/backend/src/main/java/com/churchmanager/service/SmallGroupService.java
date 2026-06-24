package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.smallgroup.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.Customer;
import com.churchmanager.entity.SmallGroup;
import com.churchmanager.entity.SmallGroupMember;
import com.churchmanager.exception.BadRequestException;
import com.churchmanager.exception.InvalidLeaderException;
import com.churchmanager.exception.MemberAlreadyInGroupException;
import com.churchmanager.exception.MemberNotInGroupException;
import com.churchmanager.exception.SmallGroupNotFoundException;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.SmallGroupMemberRepository;
import com.churchmanager.repository.SmallGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmallGroupService {

    private final SmallGroupRepository smallGroupRepository;
    private final SmallGroupMemberRepository smallGroupMemberRepository;
    private final MemberRepository memberRepository;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    // ==================== CRUD ====================

    @Transactional
    public SmallGroupResponseDTO createGroup(SmallGroupRequestDTO request, UUID tenantId) {
        String name = request.getName().trim();
        if (smallGroupRepository.existsByTenantIdAndNameIgnoreCase(tenantId, name)) {
            throw new BadRequestException("Já existe um grupo com o nome '" + name + "' nesta igreja.");
        }

        Tenant church = new Tenant();
        church.setId(tenantId);

        SmallGroup group = SmallGroup.builder()
                .tenant(church)
                .name(name)
                .description(request.getDescription() != null ? request.getDescription() : "")
                .meetingDay(request.getMeetingDay() != null ? request.getMeetingDay() : "")
                .meetingTime(parseTime(request.getMeetingTime()))
                .address(request.getAddress() != null ? request.getAddress() : "")
                .city(request.getCity() != null ? request.getCity() : "")
                .neighborhood(request.getNeighborhood() != null ? request.getNeighborhood() : "")
                .capacity(request.getCapacity() != null ? request.getCapacity() : 15)
                .status(request.getStatus() != null && !request.getStatus().isBlank() ? request.getStatus() : "active")
                .build();

        if (request.getLeaderId() != null) {
            group.setLeader(resolveMember(request.getLeaderId(), tenantId, "líder"));
        }
        if (request.getCoLeaderId() != null) {
            group.setCoLeader(resolveMember(request.getCoLeaderId(), tenantId, "co-líder"));
        }

        group = smallGroupRepository.save(group);
        log.info("Grupo pequeno criado: {} - {}", group.getId(), group.getName());
        return mapToResponse(group, 0L);
    }

    @Transactional(readOnly = true)
    public SmallGroupResponseDTO getGroup(UUID id, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(id, tenantId);
        long count = smallGroupMemberRepository.countBySmallGroupId(group.getId());
        return mapToResponse(group, count);
    }

    @Transactional
    public SmallGroupResponseDTO updateGroup(UUID id, SmallGroupRequestDTO request, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(id, tenantId);
        String name = request.getName().trim();

        if (smallGroupRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, id)) {
            throw new BadRequestException("Já existe outro grupo com o nome '" + name + "' nesta igreja.");
        }

        group.setName(name);
        if (request.getDescription() != null) group.setDescription(request.getDescription());
        if (request.getMeetingDay() != null) group.setMeetingDay(request.getMeetingDay());
        if (request.getMeetingTime() != null) group.setMeetingTime(parseTime(request.getMeetingTime()));
        if (request.getAddress() != null) group.setAddress(request.getAddress());
        if (request.getCity() != null) group.setCity(request.getCity());
        if (request.getNeighborhood() != null) group.setNeighborhood(request.getNeighborhood());
        if (request.getCapacity() != null) group.setCapacity(request.getCapacity());
        if (request.getStatus() != null && !request.getStatus().isBlank()) group.setStatus(request.getStatus());

        if (request.getLeaderId() != null) {
            group.setLeader(resolveMember(request.getLeaderId(), tenantId, "líder"));
        }
        if (request.getCoLeaderId() != null) {
            group.setCoLeader(resolveMember(request.getCoLeaderId(), tenantId, "co-líder"));
        }

        group = smallGroupRepository.save(group);
        log.info("Grupo pequeno atualizado: {}", id);
        long count = smallGroupMemberRepository.countBySmallGroupId(group.getId());
        return mapToResponse(group, count);
    }

    @Transactional
    public void deleteGroup(UUID id, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(id, tenantId);
        // Remover todos os membros do grupo antes de excluir
        smallGroupMemberRepository.deleteBySmallGroupId(group.getId());
        smallGroupRepository.delete(group);
        log.info("Grupo pequeno excluído (e seus membros removidos): {}", id);
    }

    // ==================== LISTAGEM ====================

    @Transactional(readOnly = true)
    public PageResponse<SmallGroupListResponseDTO> listGroups(SmallGroupFilterDTO filter, UUID tenantId, int page, int size) {
        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        String status = blankToNull(filter.getStatus());
        String meetingDay = blankToNull(filter.getMeetingDay());
        String search = blankToNull(filter.getSearch());
        boolean withoutLeader = Boolean.TRUE.equals(filter.getWithoutLeader());

        Page<SmallGroup> groupPage = smallGroupRepository.findAllByTenantIdWithFilters(
                tenantId, status, meetingDay, withoutLeader, search, pageable);

        List<SmallGroupListResponseDTO> content = groupPage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<SmallGroupListResponseDTO>builder()
                .content(content)
                .page(groupPage.getNumber())
                .size(groupPage.getSize())
                .totalElements(groupPage.getTotalElements())
                .totalPages(groupPage.getTotalPages())
                .first(groupPage.isFirst())
                .last(groupPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public List<SmallGroupListResponseDTO> listGroupsWithoutLeader(UUID tenantId) {
        return smallGroupRepository.findByTenantIdAndLeaderIsNullOrderByNameAsc(tenantId).stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());
    }

    // ==================== MEMBROS ====================

    @Transactional(readOnly = true)
    public List<SmallGroupMemberResponseDTO> listMembers(UUID groupId, UUID tenantId) {
        findGroupOrThrow(groupId, tenantId); // valida existência + multi-tenancy
        return smallGroupMemberRepository.findAllBySmallGroupId(groupId).stream()
                .map(this::mapToMemberResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public SmallGroupMemberResponseDTO addMember(UUID groupId, UUID memberId, AddMemberToGroupDTO request, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(groupId, tenantId);
        Customer member = memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new BadRequestException("Membro não encontrado nesta igreja com ID: " + memberId));

        if (smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)) {
            throw new MemberAlreadyInGroupException(
                    "O membro '" + member.getFullName() + "' já faz parte deste grupo.");
        }

        LocalDate joinedAt = (request != null && request.getJoinedAt() != null)
                ? request.getJoinedAt() : LocalDate.now();

        SmallGroupMember sgm = SmallGroupMember.builder()
                .smallGroup(group)
                .member(member)
                .joinedAt(joinedAt)
                .isActive(true)
                .build();

        sgm = smallGroupMemberRepository.save(sgm);
        log.info("Membro {} adicionado ao grupo {}", memberId, groupId);
        return mapToMemberResponse(sgm);
    }

    @Transactional
    public void removeMember(UUID groupId, UUID memberId, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(groupId, tenantId);
        SmallGroupMember sgm = smallGroupMemberRepository.findBySmallGroupIdAndMemberId(groupId, memberId)
                .orElseThrow(() -> new MemberNotInGroupException(
                        "O membro informado não faz parte deste grupo."));

        // Se o membro removido for o líder, remover a liderança do grupo
        if (group.getLeader() != null && memberId.equals(group.getLeader().getId())) {
            group.setLeader(null);
            smallGroupRepository.save(group);
            log.info("Membro {} era líder do grupo {} - liderança removida", memberId, groupId);
        }
        // Se o membro removido for o co-líder, remover também
        if (group.getCoLeader() != null && memberId.equals(group.getCoLeader().getId())) {
            group.setCoLeader(null);
            smallGroupRepository.save(group);
        }

        smallGroupMemberRepository.delete(sgm);
        log.info("Membro {} removido do grupo {}", memberId, groupId);
    }

    @Transactional
    public SmallGroupResponseDTO setLeader(UUID groupId, SetLeaderDTO request, UUID tenantId) {
        SmallGroup group = findGroupOrThrow(groupId, tenantId);
        UUID memberId = request.getMemberId();

        Customer member = memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new InvalidLeaderException(
                        "O líder deve ser um membro válido desta igreja. Membro não encontrado com ID: " + memberId));

        // O líder deve fazer parte do grupo
        if (!smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)) {
            // adiciona automaticamente o líder como membro do grupo
            SmallGroupMember sgm = SmallGroupMember.builder()
                    .smallGroup(group)
                    .member(member)
                    .joinedAt(LocalDate.now())
                    .isActive(true)
                    .build();
            smallGroupMemberRepository.save(sgm);
            log.info("Líder {} adicionado automaticamente como membro do grupo {}", memberId, groupId);
        }

        group.setLeader(member);
        group = smallGroupRepository.save(group);
        log.info("Líder do grupo {} definido como membro {}", groupId, memberId);

        long count = smallGroupMemberRepository.countBySmallGroupId(group.getId());
        return mapToResponse(group, count);
    }

    // ==================== ESTATÍSTICAS ====================

    @Transactional(readOnly = true)
    public SmallGroupStatisticsDTO getStatistics(UUID tenantId) {
        long totalGroups = smallGroupRepository.countByTenantId(tenantId);
        long activeGroups = smallGroupRepository.countByTenantIdAndStatus(tenantId, "active");
        long groupsWithoutLeader = smallGroupRepository.countByTenantIdAndLeaderIsNull(tenantId);
        long totalMembersInGroups = smallGroupMemberRepository.countTotalMembersInGroups(tenantId);
        double average = totalGroups > 0 ? (double) totalMembersInGroups / totalGroups : 0.0;
        average = Math.round(average * 100.0) / 100.0;

        List<SmallGroupStatisticsDTO.StatusCount> byStatus = smallGroupRepository.countGroupedByStatus(tenantId).stream()
                .map(row -> SmallGroupStatisticsDTO.StatusCount.builder()
                        .status((String) row[0])
                        .count(toLong(row[1]))
                        .build())
                .collect(Collectors.toList());

        return SmallGroupStatisticsDTO.builder()
                .totalGroups(totalGroups)
                .activeGroups(activeGroups)
                .totalMembersInGroups(totalMembersInGroups)
                .averageMembersPerGroup(average)
                .groupsWithoutLeader(groupsWithoutLeader)
                .byStatus(byStatus)
                .build();
    }

    // ==================== HELPERS ====================

    private SmallGroup findGroupOrThrow(UUID id, UUID tenantId) {
        return smallGroupRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new SmallGroupNotFoundException(id));
    }

    private Customer resolveMember(UUID memberId, UUID tenantId, String role) {
        return memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new InvalidLeaderException(
                        "O " + role + " deve ser um membro válido desta igreja. Membro não encontrado com ID: " + memberId));
    }

    private LocalTime parseTime(String time) {
        if (time == null || time.isBlank()) return null;
        try {
            return LocalTime.parse(time.trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Horário de reunião inválido: '" + time + "'. Use o formato HH:mm (ex.: 19:30).");
        }
    }

    private String blankToNull(String s) {
        return (s != null && !s.isBlank()) ? s : null;
    }

    private Sort buildSort(SmallGroupFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "name";

        Map<String, String> validFields = Map.of(
                "name", "name",
                "status", "status",
                "meetingDay", "meetingDay",
                "capacity", "capacity",
                "createdAt", "createdAt"
        );
        String field = validFields.getOrDefault(sortBy, "name");
        Sort.Direction direction = "desc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, field);
    }

    private SmallGroupResponseDTO mapToResponse(SmallGroup g, long memberCount) {
        UUID leaderId = null;
        String leaderName = null;
        if (g.getLeader() != null) {
            leaderId = g.getLeader().getId();
            leaderName = g.getLeader().getFullName();
        }
        UUID coLeaderId = null;
        String coLeaderName = null;
        if (g.getCoLeader() != null) {
            coLeaderId = g.getCoLeader().getId();
            coLeaderName = g.getCoLeader().getFullName();
        }

        return SmallGroupResponseDTO.builder()
                .id(g.getId())
                .name(g.getName())
                .description(g.getDescription())
                .leaderId(leaderId)
                .leaderName(leaderName)
                .coLeaderId(coLeaderId)
                .coLeaderName(coLeaderName)
                .meetingDay(g.getMeetingDay())
                .meetingTime(g.getMeetingTime() != null ? g.getMeetingTime().format(TIME_FORMAT) : null)
                .address(g.getAddress())
                .city(g.getCity())
                .neighborhood(g.getNeighborhood())
                .capacity(g.getCapacity())
                .status(g.getStatus())
                .memberCount(memberCount)
                .tenantId(g.getTenant().getId())
                .createdAt(g.getCreatedAt())
                .updatedAt(g.getUpdatedAt())
                .build();
    }

    private SmallGroupListResponseDTO mapToListResponse(SmallGroup g) {
        long count = smallGroupMemberRepository.countBySmallGroupId(g.getId());
        return SmallGroupListResponseDTO.builder()
                .id(g.getId())
                .name(g.getName())
                .leaderName(g.getLeader() != null ? g.getLeader().getFullName() : null)
                .meetingDay(g.getMeetingDay())
                .meetingTime(g.getMeetingTime() != null ? g.getMeetingTime().format(TIME_FORMAT) : null)
                .memberCount(count)
                .capacity(g.getCapacity())
                .status(g.getStatus())
                .build();
    }

    private SmallGroupMemberResponseDTO mapToMemberResponse(SmallGroupMember sgm) {
        Customer m = sgm.getMember();
        return SmallGroupMemberResponseDTO.builder()
                .id(sgm.getId())
                .memberId(m.getId())
                .memberName(m.getFullName())
                .joinedAt(sgm.getJoinedAt())
                .isActive(sgm.getIsActive())
                .build();
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }
}
