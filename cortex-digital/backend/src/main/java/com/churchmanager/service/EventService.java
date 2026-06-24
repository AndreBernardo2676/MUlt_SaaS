package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.event.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.Event;
import com.churchmanager.entity.enums.EventStatus;
import com.churchmanager.entity.enums.EventType;
import com.churchmanager.exception.BadRequestException;
import com.churchmanager.exception.EventNotFoundException;
import com.churchmanager.exception.InvalidEventDateException;
import com.churchmanager.repository.EventRepository;
import com.churchmanager.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final UserProfileRepository userProfileRepository;

    private static final Locale PT_BR = new Locale("pt", "BR");

    // ==================== CRUD ====================

    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO request, UUID tenantId, UUID userId) {
        EventType eventType = parseEventType(request.getEventType());
        validateDates(request.getStartDatetime(), request.getEndDatetime());

        Tenant church = new Tenant();
        church.setId(tenantId);

        Event.EventBuilder builder = Event.builder()
                .tenant(church)
                .title(request.getTitle().trim())
                .description(request.getDescription() != null ? request.getDescription() : "")
                .eventType(eventType)
                .startDatetime(request.getStartDatetime())
                .endDatetime(request.getEndDatetime())
                .location(request.getLocation() != null ? request.getLocation().trim() : "")
                .address(request.getAddress() != null ? request.getAddress().trim() : "")
                .capacity(request.getCapacity())
                .isPublic(request.getIsPublic() != null ? request.getIsPublic() : true)
                .status(request.getStatus() != null ? parseStatus(request.getStatus()) : EventStatus.SCHEDULED);

        if (userId != null) {
            userProfileRepository.findById(userId).ifPresent(builder::createdBy);
        }

        Event event = eventRepository.save(builder.build());
        log.info("Evento criado: {} - {} ({})", event.getId(), event.getTitle(), eventType.getValue());
        return mapToResponse(event);
    }

    @Transactional(readOnly = true)
    public EventResponseDTO getEvent(UUID id, UUID tenantId) {
        return mapToResponse(findEventOrThrow(id, tenantId));
    }

    @Transactional
    public EventResponseDTO updateEvent(UUID id, EventRequestDTO request, UUID tenantId) {
        Event event = findEventOrThrow(id, tenantId);
        EventType eventType = parseEventType(request.getEventType());
        validateDates(request.getStartDatetime(), request.getEndDatetime());

        event.setTitle(request.getTitle().trim());
        if (request.getDescription() != null) event.setDescription(request.getDescription());
        event.setEventType(eventType);
        event.setStartDatetime(request.getStartDatetime());
        event.setEndDatetime(request.getEndDatetime());
        if (request.getLocation() != null) event.setLocation(request.getLocation().trim());
        if (request.getAddress() != null) event.setAddress(request.getAddress().trim());
        event.setCapacity(request.getCapacity());
        if (request.getIsPublic() != null) event.setIsPublic(request.getIsPublic());
        if (request.getStatus() != null) event.setStatus(parseStatus(request.getStatus()));

        event = eventRepository.save(event);
        log.info("Evento atualizado: {}", id);
        return mapToResponse(event);
    }

    @Transactional
    public void deleteEvent(UUID id, UUID tenantId) {
        Event event = findEventOrThrow(id, tenantId);
        eventRepository.delete(event);
        log.info("Evento excluído: {}", id);
    }

    // ==================== LISTAGEM ====================

    @Transactional(readOnly = true)
    public PageResponse<EventListResponseDTO> listEvents(EventFilterDTO filter, UUID tenantId, int page, int size) {
        Sort sort = buildSort(filter);
        Pageable pageable = PageRequest.of(page, size, sort);

        EventType eventType = parseEventTypeNullable(filter.getEventType());
        EventStatus status = parseStatusNullable(filter.getStatus());
        LocalDateTime startDate = filter.getStartDate() != null ? filter.getStartDate().atStartOfDay() : null;
        LocalDateTime endDate = filter.getEndDate() != null ? filter.getEndDate().atTime(23, 59, 59) : null;
        String search = (filter.getSearch() != null && !filter.getSearch().isBlank()) ? filter.getSearch() : null;

        Page<Event> eventPage = eventRepository.findAllByTenantIdWithFilters(
                tenantId, eventType, status, startDate, endDate, search, pageable);

        List<EventListResponseDTO> content = eventPage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<EventListResponseDTO>builder()
                .content(content)
                .page(eventPage.getNumber())
                .size(eventPage.getSize())
                .totalElements(eventPage.getTotalElements())
                .totalPages(eventPage.getTotalPages())
                .first(eventPage.isFirst())
                .last(eventPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<EventListResponseDTO> listUpcoming(UUID tenantId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Event> eventPage = eventRepository.findUpcoming(tenantId, LocalDateTime.now(), pageable);

        List<EventListResponseDTO> content = eventPage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<EventListResponseDTO>builder()
                .content(content)
                .page(eventPage.getNumber())
                .size(eventPage.getSize())
                .totalElements(eventPage.getTotalElements())
                .totalPages(eventPage.getTotalPages())
                .first(eventPage.isFirst())
                .last(eventPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<EventListResponseDTO> listPast(UUID tenantId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Event> eventPage = eventRepository.findPast(tenantId, LocalDateTime.now(), pageable);

        List<EventListResponseDTO> content = eventPage.getContent().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());

        return PageResponse.<EventListResponseDTO>builder()
                .content(content)
                .page(eventPage.getNumber())
                .size(eventPage.getSize())
                .totalElements(eventPage.getTotalElements())
                .totalPages(eventPage.getTotalPages())
                .first(eventPage.isFirst())
                .last(eventPage.isLast())
                .build();
    }

    // ==================== ESTATÍSTICAS ====================

    @Transactional(readOnly = true)
    public EventStatisticsDTO getStatistics(UUID tenantId) {
        LocalDateTime now = LocalDateTime.now();
        long total = eventRepository.countByTenantId(tenantId);
        long upcoming = eventRepository.countUpcoming(tenantId, now);
        long past = eventRepository.countPast(tenantId, now);
        long cancelled = eventRepository.countByTenantIdAndStatus(tenantId, EventStatus.CANCELLED);

        // Por tipo
        List<EventStatisticsDTO.TypeCount> byType = eventRepository.countGroupedByType(tenantId).stream()
                .map(row -> EventStatisticsDTO.TypeCount.builder()
                        .type(((EventType) row[0]).getValue())
                        .count(toLong(row[1]))
                        .build())
                .collect(Collectors.toList());

        // Por mês (últimos 6 meses)
        YearMonth current = YearMonth.now();
        YearMonth start = current.minusMonths(5);
        LocalDateTime startDate = start.atDay(1).atStartOfDay();

        Map<String, Long> monthMap = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = start.plusMonths(i);
            monthMap.put(ym.toString(), 0L);
        }

        for (Object[] row : eventRepository.countGroupedByMonth(tenantId, startDate)) {
            int year = toInt(row[0]);
            int month = toInt(row[1]);
            String key = String.format("%04d-%02d", year, month);
            if (monthMap.containsKey(key)) {
                monthMap.put(key, toLong(row[2]));
            }
        }

        List<EventStatisticsDTO.MonthCount> byMonth = monthMap.entrySet().stream()
                .map(entry -> {
                    YearMonth ym = YearMonth.parse(entry.getKey());
                    String label = ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR) + "/" + ym.getYear();
                    return EventStatisticsDTO.MonthCount.builder()
                            .month(entry.getKey())
                            .monthLabel(label)
                            .count(entry.getValue())
                            .build();
                })
                .collect(Collectors.toList());

        return EventStatisticsDTO.builder()
                .totalEvents(total)
                .upcomingEvents(upcoming)
                .pastEvents(past)
                .cancelledEvents(cancelled)
                .byType(byType)
                .byMonth(byMonth)
                .build();
    }

    // ==================== VALIDAÇÕES ====================

    private void validateDates(LocalDateTime start, LocalDateTime end) {
        if (start == null) {
            throw new InvalidEventDateException("A data/hora de início é obrigatória.");
        }
        if (end != null && end.isBefore(start)) {
            throw new InvalidEventDateException("A data/hora de término deve ser posterior à data/hora de início.");
        }
    }

    // ==================== HELPERS ====================

    private Event findEventOrThrow(UUID id, UUID tenantId) {
        return eventRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EventNotFoundException(id));
    }

    private EventType parseEventType(String type) {
        if (type == null || type.isBlank()) {
            throw new BadRequestException("Tipo de evento é obrigatório. Valores: worship, conference, seminar, meeting, rehearsal, event, other.");
        }
        try {
            return EventType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Tipo de evento inválido: '" + type + "'. Valores: worship, conference, seminar, meeting, rehearsal, event, other.");
        }
    }

    private EventType parseEventTypeNullable(String type) {
        if (type == null || type.isBlank()) return null;
        try { return EventType.valueOf(type.toUpperCase()); }
        catch (IllegalArgumentException e) { return null; }
    }

    private EventStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new BadRequestException("Status inválido. Valores: scheduled, ongoing, completed, cancelled.");
        }
        try {
            return EventStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Status inválido: '" + status + "'. Valores: scheduled, ongoing, completed, cancelled.");
        }
    }

    private EventStatus parseStatusNullable(String status) {
        if (status == null || status.isBlank()) return null;
        try { return EventStatus.valueOf(status.toUpperCase()); }
        catch (IllegalArgumentException e) { return null; }
    }

    private Sort buildSort(EventFilterDTO filter) {
        String sortBy = filter.getSortBy();
        if (sortBy == null || sortBy.isBlank()) sortBy = "startDatetime";

        Map<String, String> validFields = Map.of(
                "startDatetime", "startDatetime",
                "title", "title",
                "eventType", "eventType",
                "status", "status",
                "createdAt", "createdAt"
        );
        String field = validFields.getOrDefault(sortBy, "startDatetime");
        Sort.Direction direction = "asc".equalsIgnoreCase(filter.getSortDir())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private EventResponseDTO mapToResponse(Event e) {
        UUID createdById = null;
        String createdByName = null;
        if (e.getCreatedBy() != null) {
            createdById = e.getCreatedBy().getId();
            createdByName = e.getCreatedBy().getFullName();
        }

        return EventResponseDTO.builder()
                .id(e.getId())
                .title(e.getTitle())
                .description(e.getDescription())
                .eventType(e.getEventType().getValue())
                .startDatetime(e.getStartDatetime())
                .endDatetime(e.getEndDatetime())
                .location(e.getLocation())
                .address(e.getAddress())
                .capacity(e.getCapacity())
                .isPublic(e.getIsPublic())
                .status(e.getStatus().getValue())
                .tenantId(e.getTenant().getId())
                .createdById(createdById)
                .createdByName(createdByName)
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private EventListResponseDTO mapToListResponse(Event e) {
        return EventListResponseDTO.builder()
                .id(e.getId())
                .title(e.getTitle())
                .eventType(e.getEventType().getValue())
                .startDatetime(e.getStartDatetime())
                .endDatetime(e.getEndDatetime())
                .location(e.getLocation())
                .status(e.getStatus().getValue())
                .isPublic(e.getIsPublic())
                .build();
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }

    private int toInt(Object o) {
        if (o == null) return 0;
        if (o instanceof Number n) return n.intValue();
        return Integer.parseInt(o.toString());
    }
}
