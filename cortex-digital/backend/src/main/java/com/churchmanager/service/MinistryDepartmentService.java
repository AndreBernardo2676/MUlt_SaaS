package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.Customer;
import com.churchmanager.entity.MinistryDepartment;
import com.churchmanager.entity.MinistryDepartmentMember;
import com.churchmanager.exception.BadRequestException;
import com.churchmanager.exception.InvalidLeaderException;
import com.churchmanager.exception.MemberAlreadyInMinistryException;
import com.churchmanager.exception.MemberNotInMinistryException;
import com.churchmanager.exception.MinistryDepartmentNotFoundException;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.MinistryDepartmentMemberRepository;
import com.churchmanager.repository.MinistryDepartmentRepository;
import com.churchmanager.repository.MinistryScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinistryDepartmentService {

    private final MinistryDepartmentRepository departmentRepository;
    private final MinistryDepartmentMemberRepository departmentMemberRepository;
    private final MinistryScheduleRepository scheduleRepository;
    private final MemberRepository memberRepository;

    // ==================== CRUD ====================

    @Transactional
    public MinistryDepartmentResponseDTO createDepartment(MinistryDepartmentRequestDTO request, UUID tenantId) {
        String name = request.getName().trim();
        if (departmentRepository.existsByTenantIdAndNameIgnoreCase(tenantId, name)) {
            throw new BadRequestException("Já existe um departamento com o nome '" + name + "' nesta igreja.");
        }

        Tenant church = new Tenant();
        church.setId(tenantId);

        MinistryDepartment dept = MinistryDepartment.builder()
                .tenant(church)
                .name(name)
                .description(request.getDescription() != null ? request.getDescription() : "")
                .color(request.getColor() != null ? request.getColor() : "#3b82f6")
                .icon(request.getIcon() != null ? request.getIcon() : "users")
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        if (request.getLeaderId() != null) {
            dept.setLeader(resolveMember(request.getLeaderId(), tenantId));
        }

        dept = departmentRepository.save(dept);
        log.info("Departamento ministerial criado: {} - {}", dept.getId(), dept.getName());
        return mapToResponse(dept, 0L);
    }

    @Transactional(readOnly = true)
    public MinistryDepartmentResponseDTO getDepartment(UUID id, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(id, tenantId);
        long count = departmentMemberRepository.countByDepartmentId(dept.getId());
        return mapToResponse(dept, count);
    }

    @Transactional
    public MinistryDepartmentResponseDTO updateDepartment(UUID id, MinistryDepartmentRequestDTO request, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(id, tenantId);
        String name = request.getName().trim();

        if (departmentRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, id)) {
            throw new BadRequestException("Já existe outro departamento com o nome '" + name + "' nesta igreja.");
        }

        dept.setName(name);
        if (request.getDescription() != null) dept.setDescription(request.getDescription());
        if (request.getColor() != null) dept.setColor(request.getColor());
        if (request.getIcon() != null) dept.setIcon(request.getIcon());
        if (request.getIsActive() != null) dept.setIsActive(request.getIsActive());

        if (request.getLeaderId() != null) {
            dept.setLeader(resolveMember(request.getLeaderId(), tenantId));
        }

        dept = departmentRepository.save(dept);
        log.info("Departamento ministerial atualizado: {}", id);
        long count = departmentMemberRepository.countByDepartmentId(dept.getId());
        return mapToResponse(dept, count);
    }

    @Transactional
    public void deleteDepartment(UUID id, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(id, tenantId);
        departmentMemberRepository.deleteByDepartmentId(dept.getId());
        departmentRepository.delete(dept);
        log.info("Departamento ministerial excluído (e seus membros removidos): {}", id);
    }

    // ==================== LISTAGEM ====================

    @Transactional(readOnly = true)
    public PageResponse<MinistryDepartmentListResponseDTO> listDepartments(MinistryFilterDTO filter, UUID tenantId, int page, int size) {
        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        Boolean isActive = filter.getIsActive();
        String search = blankToNull(filter.getSearch());

        Page<MinistryDepartment> deptPage = departmentRepository.findAllByTenantIdWithFilters(
                tenantId, isActive, search, pageable);

        List<MinistryDepartmentListResponseDTO> content = deptPage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<MinistryDepartmentListResponseDTO>builder()
                .content(content)
                .page(deptPage.getNumber())
                .size(deptPage.getSize())
                .totalElements(deptPage.getTotalElements())
                .totalPages(deptPage.getTotalPages())
                .first(deptPage.isFirst())
                .last(deptPage.isLast())
                .build();
    }

    // ==================== MEMBROS ====================

    @Transactional(readOnly = true)
    public List<MinistryDepartmentMemberResponseDTO> listMembers(UUID departmentId, UUID tenantId) {
        findDepartmentOrThrow(departmentId, tenantId);
        return departmentMemberRepository.findAllByDepartmentId(departmentId).stream()
                .map(this::mapToMemberResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public MinistryDepartmentMemberResponseDTO addMember(UUID departmentId, UUID memberId,
                                                          AddMemberToMinistryDTO request, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(departmentId, tenantId);
        Customer member = memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new BadRequestException("Membro não encontrado nesta igreja com ID: " + memberId));

        if (departmentMemberRepository.existsByDepartmentIdAndMemberId(departmentId, memberId)) {
            throw new MemberAlreadyInMinistryException(
                    "O membro '" + member.getFullName() + "' já faz parte deste departamento.");
        }

        String rolePosition = (request != null && request.getRolePosition() != null)
                ? request.getRolePosition() : "";
        LocalDate joinedAt = (request != null && request.getJoinedAt() != null)
                ? request.getJoinedAt() : LocalDate.now();

        MinistryDepartmentMember mdm = MinistryDepartmentMember.builder()
                .department(dept)
                .member(member)
                .rolePosition(rolePosition)
                .joinedAt(joinedAt)
                .isActive(true)
                .build();

        mdm = departmentMemberRepository.save(mdm);
        log.info("Membro {} adicionado ao departamento {}", memberId, departmentId);
        return mapToMemberResponse(mdm);
    }

    @Transactional
    public void removeMember(UUID departmentId, UUID memberId, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(departmentId, tenantId);
        MinistryDepartmentMember mdm = departmentMemberRepository.findByDepartmentIdAndMemberId(departmentId, memberId)
                .orElseThrow(() -> new MemberNotInMinistryException(
                        "O membro informado não faz parte deste departamento."));

        // Se o membro removido for o líder, remover a liderança
        if (dept.getLeader() != null && memberId.equals(dept.getLeader().getId())) {
            dept.setLeader(null);
            departmentRepository.save(dept);
            log.info("Membro {} era líder do departamento {} - liderança removida", memberId, departmentId);
        }

        departmentMemberRepository.delete(mdm);
        log.info("Membro {} removido do departamento {}", memberId, departmentId);
    }

    @Transactional
    public MinistryDepartmentResponseDTO setLeader(UUID departmentId, SetMinistryLeaderDTO request, UUID tenantId) {
        MinistryDepartment dept = findDepartmentOrThrow(departmentId, tenantId);
        UUID memberId = request.getMemberId();

        Customer member = memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new InvalidLeaderException(
                        "O líder deve ser um membro válido desta igreja. Membro não encontrado com ID: " + memberId));

        // Adicionar automaticamente como membro se não pertencer ao departamento
        if (!departmentMemberRepository.existsByDepartmentIdAndMemberId(departmentId, memberId)) {
            MinistryDepartmentMember mdm = MinistryDepartmentMember.builder()
                    .department(dept)
                    .member(member)
                    .rolePosition("Líder")
                    .joinedAt(LocalDate.now())
                    .isActive(true)
                    .build();
            departmentMemberRepository.save(mdm);
            log.info("Líder {} adicionado automaticamente como membro do departamento {}", memberId, departmentId);
        }

        dept.setLeader(member);
        dept = departmentRepository.save(dept);
        log.info("Líder do departamento {} definido como membro {}", departmentId, memberId);

        long count = departmentMemberRepository.countByDepartmentId(dept.getId());
        return mapToResponse(dept, count);
    }

    // ==================== ESTATÍSTICAS ====================

    @Transactional(readOnly = true)
    public MinistryStatisticsDTO getStatistics(UUID tenantId) {
        long totalDepts = departmentRepository.countByTenantId(tenantId);
        long activeDepts = departmentRepository.countByTenantIdAndIsActive(tenantId, true);
        long deptsWithoutLeader = departmentRepository.countByTenantIdAndLeaderIsNull(tenantId);
        long totalMembers = departmentMemberRepository.countTotalMembersInDepartments(tenantId);
        long totalSchedules = scheduleRepository.countByTenantId(tenantId);
        long upcomingSchedules = scheduleRepository.countUpcoming(tenantId, LocalDate.now());
        double avg = totalDepts > 0 ? (double) totalMembers / totalDepts : 0.0;
        avg = Math.round(avg * 100.0) / 100.0;

        // Dados por departamento
        Map<UUID, Long> membersByDept = departmentMemberRepository.countMembersGroupedByDepartment(tenantId).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> toLong(r[1])));
        Map<UUID, Long> schedulesByDept = scheduleRepository.countSchedulesGroupedByDepartment(tenantId).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> toLong(r[1])));

        List<MinistryStatisticsDTO.DepartmentCount> byDepartment = departmentRepository.findAllByTenantId(tenantId).stream()
                .map(d -> MinistryStatisticsDTO.DepartmentCount.builder()
                        .departmentName(d.getName())
                        .memberCount(membersByDept.getOrDefault(d.getId(), 0L))
                        .scheduleCount(schedulesByDept.getOrDefault(d.getId(), 0L))
                        .build())
                .sorted(Comparator.comparing(MinistryStatisticsDTO.DepartmentCount::getMemberCount).reversed())
                .collect(Collectors.toList());

        return MinistryStatisticsDTO.builder()
                .totalDepartments(totalDepts)
                .activeDepartments(activeDepts)
                .totalMembersInDepartments(totalMembers)
                .averageMembersPerDepartment(avg)
                .departmentsWithoutLeader(deptsWithoutLeader)
                .totalSchedules(totalSchedules)
                .upcomingSchedules(upcomingSchedules)
                .byDepartment(byDepartment)
                .build();
    }

    // ==================== HELPERS ====================

    private MinistryDepartment findDepartmentOrThrow(UUID id, UUID tenantId) {
        return departmentRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new MinistryDepartmentNotFoundException(id));
    }

    private Customer resolveMember(UUID memberId, UUID tenantId) {
        return memberRepository.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new InvalidLeaderException(
                        "O líder deve ser um membro válido desta igreja. Membro não encontrado com ID: " + memberId));
    }

    private String blankToNull(String s) {
        return (s != null && !s.isBlank()) ? s : null;
    }

    private Sort buildSort(MinistryFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "name";
        Map<String, String> validFields = Map.of(
                "name", "name",
                "createdAt", "createdAt",
                "isActive", "isActive"
        );
        String field = validFields.getOrDefault(sortBy, "name");
        Sort.Direction direction = "desc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, field);
    }

    private MinistryDepartmentResponseDTO mapToResponse(MinistryDepartment d, long memberCount) {
        UUID leaderId = null;
        String leaderName = null;
        if (d.getLeader() != null) {
            leaderId = d.getLeader().getId();
            leaderName = d.getLeader().getFullName();
        }
        return MinistryDepartmentResponseDTO.builder()
                .id(d.getId())
                .name(d.getName())
                .description(d.getDescription())
                .color(d.getColor())
                .icon(d.getIcon())
                .leaderId(leaderId)
                .leaderName(leaderName)
                .isActive(d.getIsActive())
                .memberCount(memberCount)
                .tenantId(d.getTenant().getId())
                .createdAt(d.getCreatedAt())
                .build();
    }

    private MinistryDepartmentListResponseDTO mapToListResponse(MinistryDepartment d) {
        long count = departmentMemberRepository.countByDepartmentId(d.getId());
        return MinistryDepartmentListResponseDTO.builder()
                .id(d.getId())
                .name(d.getName())
                .color(d.getColor())
                .icon(d.getIcon())
                .leaderName(d.getLeader() != null ? d.getLeader().getFullName() : null)
                .memberCount(count)
                .isActive(d.getIsActive())
                .build();
    }

    private MinistryDepartmentMemberResponseDTO mapToMemberResponse(MinistryDepartmentMember mdm) {
        Customer m = mdm.getMember();
        return MinistryDepartmentMemberResponseDTO.builder()
                .id(mdm.getId())
                .memberId(m.getId())
                .memberName(m.getFullName())
                .rolePosition(mdm.getRolePosition())
                .joinedAt(mdm.getJoinedAt())
                .isActive(mdm.getIsActive())
                .build();
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }
}
