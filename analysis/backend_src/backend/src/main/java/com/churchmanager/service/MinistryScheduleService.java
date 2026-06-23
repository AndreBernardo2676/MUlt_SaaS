package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.entity.*;
import com.churchmanager.entity.enums.ScheduleStatus;
import com.churchmanager.exception.BadRequestException;
import com.churchmanager.exception.InvalidScheduleDateException;
import com.churchmanager.exception.MinistryScheduleNotFoundException;
import com.churchmanager.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinistryScheduleService {

    private final MinistryScheduleRepository scheduleRepository;
    private final MinistryDepartmentRepository departmentRepository;
    private final MinistryDepartmentMemberRepository departmentMemberRepository;
    private final MemberRepository memberRepository;
    private final EventRepository eventRepository;

    // ==================== CRUD ====================

    @Transactional
    public MinistryScheduleResponseDTO createSchedule(MinistryScheduleRequestDTO request, UUID churchId) {
        MinistryDepartment dept = departmentRepository.findByIdAndChurchId(request.getDepartmentId(), churchId)
                .orElseThrow(() -> new BadRequestException(
                        "Departamento não encontrado nesta igreja com ID: " + request.getDepartmentId()));

        Member member = memberRepository.findByIdAndChurchId(request.getMemberId(), churchId)
                .orElseThrow(() -> new BadRequestException(
                        "Membro não encontrado nesta igreja com ID: " + request.getMemberId()));

        // Validar que o membro pertence ao departamento
        if (!departmentMemberRepository.existsByDepartmentIdAndMemberId(dept.getId(), member.getId())) {
            throw new BadRequestException(
                    "O membro '" + member.getFullName() + "' não pertence ao departamento '" + dept.getName() + "'. " +
                    "Adicione-o ao departamento antes de criar uma escala.");
        }

        Tenant church = new Tenant();
        church.setId(churchId);

        MinistrySchedule.MinistryScheduleBuilder builder = MinistrySchedule.builder()
                .church(church)
                .department(dept)
                .member(member)
                .role(request.getRole() != null ? request.getRole() : "")
                .scheduledDate(request.getScheduledDate())
                .status(request.getStatus() != null ? parseStatus(request.getStatus()) : ScheduleStatus.SCHEDULED)
                .notes(request.getNotes() != null ? request.getNotes() : "");

        if (request.getEventId() != null) {
            Event event = eventRepository.findByIdAndChurchId(request.getEventId(), churchId)
                    .orElseThrow(() -> new BadRequestException(
                            "Evento não encontrado nesta igreja com ID: " + request.getEventId()));
            builder.event(event);
        }

        MinistrySchedule schedule = scheduleRepository.save(builder.build());
        log.info("Escala de serviço criada: {} - membro {} no departamento {} em {}",
                schedule.getId(), member.getFullName(), dept.getName(), request.getScheduledDate());
        return mapToResponse(schedule);
    }

    @Transactional(readOnly = true)
    public MinistryScheduleResponseDTO getSchedule(UUID id, UUID churchId) {
        return mapToResponse(findScheduleOrThrow(id, churchId));
    }

    @Transactional
    public MinistryScheduleResponseDTO updateSchedule(UUID id, MinistryScheduleRequestDTO request, UUID churchId) {
        MinistrySchedule schedule = findScheduleOrThrow(id, churchId);

        MinistryDepartment dept = departmentRepository.findByIdAndChurchId(request.getDepartmentId(), churchId)
                .orElseThrow(() -> new BadRequestException(
                        "Departamento não encontrado nesta igreja com ID: " + request.getDepartmentId()));

        Member member = memberRepository.findByIdAndChurchId(request.getMemberId(), churchId)
                .orElseThrow(() -> new BadRequestException(
                        "Membro não encontrado nesta igreja com ID: " + request.getMemberId()));

        schedule.setDepartment(dept);
        schedule.setMember(member);
        schedule.setScheduledDate(request.getScheduledDate());
        if (request.getRole() != null) schedule.setRole(request.getRole());
        if (request.getStatus() != null) schedule.setStatus(parseStatus(request.getStatus()));
        if (request.getNotes() != null) schedule.setNotes(request.getNotes());

        if (request.getEventId() != null) {
            Event event = eventRepository.findByIdAndChurchId(request.getEventId(), churchId)
                    .orElseThrow(() -> new BadRequestException(
                            "Evento não encontrado nesta igreja com ID: " + request.getEventId()));
            schedule.setEvent(event);
        } else {
            schedule.setEvent(null);
        }

        schedule = scheduleRepository.save(schedule);
        log.info("Escala de serviço atualizada: {}", id);
        return mapToResponse(schedule);
    }

    @Transactional
    public void deleteSchedule(UUID id, UUID churchId) {
        MinistrySchedule schedule = findScheduleOrThrow(id, churchId);
        scheduleRepository.delete(schedule);
        log.info("Escala de serviço excluída: {}", id);
    }

    // ==================== LISTAGEM ====================

    @Transactional(readOnly = true)
    public PageResponse<MinistryScheduleListResponseDTO> listSchedules(MinistryScheduleFilterDTO filter, UUID churchId, int page, int size) {
        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        ScheduleStatus status = parseStatusNullable(filter.getStatus());
        String search = blankToNull(filter.getSearch());

        Page<MinistrySchedule> schedulePage = scheduleRepository.findAllByChurchIdWithFilters(
                churchId, filter.getDepartmentId(), filter.getMemberId(),
                status, filter.getStartDate(), filter.getEndDate(), search, pageable);

        List<MinistryScheduleListResponseDTO> content = schedulePage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<MinistryScheduleListResponseDTO>builder()
                .content(content)
                .page(schedulePage.getNumber())
                .size(schedulePage.getSize())
                .totalElements(schedulePage.getTotalElements())
                .totalPages(schedulePage.getTotalPages())
                .first(schedulePage.isFirst())
                .last(schedulePage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<MinistryScheduleListResponseDTO> listUpcoming(UUID churchId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<MinistrySchedule> schedulePage = scheduleRepository.findUpcoming(churchId, LocalDate.now(), pageable);

        List<MinistryScheduleListResponseDTO> content = schedulePage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<MinistryScheduleListResponseDTO>builder()
                .content(content)
                .page(schedulePage.getNumber())
                .size(schedulePage.getSize())
                .totalElements(schedulePage.getTotalElements())
                .totalPages(schedulePage.getTotalPages())
                .first(schedulePage.isFirst())
                .last(schedulePage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<MinistryScheduleListResponseDTO> listByMember(UUID memberId, UUID churchId, int page, int size) {
        memberRepository.findByIdAndChurchId(memberId, churchId)
                .orElseThrow(() -> new BadRequestException("Membro não encontrado nesta igreja com ID: " + memberId));

        Pageable pageable = PageRequest.of(page, size);
        Page<MinistrySchedule> schedulePage = scheduleRepository.findByMemberId(churchId, memberId, pageable);

        List<MinistryScheduleListResponseDTO> content = schedulePage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<MinistryScheduleListResponseDTO>builder()
                .content(content)
                .page(schedulePage.getNumber())
                .size(schedulePage.getSize())
                .totalElements(schedulePage.getTotalElements())
                .totalPages(schedulePage.getTotalPages())
                .first(schedulePage.isFirst())
                .last(schedulePage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public List<MinistryScheduleResponseDTO> listByDateRange(UUID churchId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new InvalidScheduleDateException("As datas de início e fim são obrigatórias para buscar escalas por período.");
        }
        if (endDate.isBefore(startDate)) {
            throw new InvalidScheduleDateException("A data final deve ser igual ou posterior à data inicial.");
        }
        return scheduleRepository.findByDateRange(churchId, startDate, endDate).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ==================== ATRIBUIR/REMOVER MEMBRO ====================

    @Transactional
    public MinistryScheduleResponseDTO assignMember(UUID scheduleId, UUID memberId, UUID churchId) {
        MinistrySchedule schedule = findScheduleOrThrow(scheduleId, churchId);

        Member member = memberRepository.findByIdAndChurchId(memberId, churchId)
                .orElseThrow(() -> new BadRequestException("Membro não encontrado nesta igreja com ID: " + memberId));

        // Validar que o membro pertence ao departamento da escala
        if (schedule.getDepartment() != null &&
            !departmentMemberRepository.existsByDepartmentIdAndMemberId(schedule.getDepartment().getId(), memberId)) {
            throw new BadRequestException(
                    "O membro '" + member.getFullName() + "' não pertence ao departamento '" +
                    schedule.getDepartment().getName() + "'.");
        }

        schedule.setMember(member);
        schedule = scheduleRepository.save(schedule);
        log.info("Membro {} atribuído à escala {}", memberId, scheduleId);
        return mapToResponse(schedule);
    }

    @Transactional
    public MinistryScheduleResponseDTO removeMemberFromSchedule(UUID scheduleId, UUID memberId, UUID churchId) {
        MinistrySchedule schedule = findScheduleOrThrow(scheduleId, churchId);

        if (schedule.getMember() == null || !schedule.getMember().getId().equals(memberId)) {
            throw new BadRequestException("O membro informado não está atribuído a esta escala.");
        }

        schedule.setStatus(ScheduleStatus.REPLACED);
        schedule = scheduleRepository.save(schedule);
        log.info("Membro {} removido da escala {} (status alterado para REPLACED)", memberId, scheduleId);
        return mapToResponse(schedule);
    }

    // ==================== HELPERS ====================

    private MinistrySchedule findScheduleOrThrow(UUID id, UUID churchId) {
        return scheduleRepository.findByIdAndChurchId(id, churchId)
                .orElseThrow(() -> new MinistryScheduleNotFoundException(id));
    }

    private ScheduleStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return ScheduleStatus.SCHEDULED;
        try {
            return ScheduleStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Status inválido: '" + status +
                    "'. Valores válidos: scheduled, confirmed, absent, replaced.");
        }
    }

    private ScheduleStatus parseStatusNullable(String status) {
        if (status == null || status.isBlank()) return null;
        try { return ScheduleStatus.valueOf(status.toUpperCase()); }
        catch (IllegalArgumentException e) { return null; }
    }

    private String blankToNull(String s) {
        return (s != null && !s.isBlank()) ? s : null;
    }

    private Sort buildSort(MinistryScheduleFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "scheduledDate";
        Map<String, String> validFields = Map.of(
                "scheduledDate", "scheduledDate",
                "role", "role",
                "status", "status",
                "createdAt", "createdAt"
        );
        String field = validFields.getOrDefault(sortBy, "scheduledDate");
        Sort.Direction direction = "asc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private MinistryScheduleResponseDTO mapToResponse(MinistrySchedule s) {
        return MinistryScheduleResponseDTO.builder()
                .id(s.getId())
                .departmentId(s.getDepartment() != null ? s.getDepartment().getId() : null)
                .departmentName(s.getDepartment() != null ? s.getDepartment().getName() : null)
                .eventId(s.getEvent() != null ? s.getEvent().getId() : null)
                .eventTitle(s.getEvent() != null ? s.getEvent().getTitle() : null)
                .memberId(s.getMember() != null ? s.getMember().getId() : null)
                .memberName(s.getMember() != null ? s.getMember().getFullName() : null)
                .role(s.getRole())
                .status(s.getStatus().getValue())
                .notes(s.getNotes())
                .scheduledDate(s.getScheduledDate())
                .churchId(s.getChurch().getId())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private MinistryScheduleListResponseDTO mapToListResponse(MinistrySchedule s) {
        return MinistryScheduleListResponseDTO.builder()
                .id(s.getId())
                .departmentName(s.getDepartment() != null ? s.getDepartment().getName() : null)
                .memberName(s.getMember() != null ? s.getMember().getFullName() : null)
                .role(s.getRole())
                .status(s.getStatus().getValue())
                .scheduledDate(s.getScheduledDate())
                .build();
    }
}
