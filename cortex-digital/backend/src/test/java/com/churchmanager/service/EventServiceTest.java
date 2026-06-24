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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private UserProfileRepository userProfileRepository;

    @InjectMocks private EventService eventService;

    private UUID tenantId;
    private UUID eventId;
    private UUID userId;
    private Tenant church;
    private Event event;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        eventId = UUID.randomUUID();
        userId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        event = Event.builder()
                .tenant(church)
                .title("Culto de Domingo")
                .description("Culto dominical")
                .eventType(EventType.WORSHIP)
                .startDatetime(LocalDateTime.now().plusDays(1))
                .endDatetime(LocalDateTime.now().plusDays(1).plusHours(2))
                .location("Templo Principal")
                .address("Rua da Igreja, 100")
                .isPublic(true)
                .status(EventStatus.SCHEDULED)
                .build();
        event.setId(eventId);
        event.setCreatedAt(LocalDateTime.now());
        event.setUpdatedAt(LocalDateTime.now());
    }

    private EventRequestDTO buildRequest(String title, String type, LocalDateTime start, LocalDateTime end) {
        return EventRequestDTO.builder()
                .title(title)
                .eventType(type)
                .startDatetime(start)
                .endDatetime(end)
                .location("Templo Principal")
                .build();
    }

    // ==================== CREATE ====================

    @Nested
    @DisplayName("Criação de evento")
    class Create {

        @Test
        @DisplayName("Deve criar evento com sucesso")
        void shouldCreate() {
            LocalDateTime start = LocalDateTime.now().plusDays(1);
            LocalDateTime end = start.plusHours(2);
            EventRequestDTO request = buildRequest("Culto de Domingo", "worship", start, end);
            when(eventRepository.save(any(Event.class))).thenReturn(event);

            EventResponseDTO response = eventService.createEvent(request, tenantId, userId);

            assertThat(response).isNotNull();
            assertThat(response.getTitle()).isEqualTo("Culto de Domingo");
            assertThat(response.getEventType()).isEqualTo("worship");
            verify(eventRepository).save(any(Event.class));
        }

        @Test
        @DisplayName("Deve criar evento sem data de término")
        void shouldCreateWithoutEndDate() {
            LocalDateTime start = LocalDateTime.now().plusDays(1);
            EventRequestDTO request = buildRequest("Reunião", "meeting", start, null);
            when(eventRepository.save(any(Event.class))).thenReturn(event);

            EventResponseDTO response = eventService.createEvent(request, tenantId, userId);

            assertThat(response).isNotNull();
            verify(eventRepository).save(any(Event.class));
        }

        @Test
        @DisplayName("Deve lançar exceção quando tipo é inválido")
        void shouldThrowWhenInvalidType() {
            LocalDateTime start = LocalDateTime.now().plusDays(1);
            EventRequestDTO request = buildRequest("Teste", "invalido", start, null);

            assertThatThrownBy(() -> eventService.createEvent(request, tenantId, userId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Tipo de evento inválido");
        }

        @Test
        @DisplayName("Deve lançar exceção quando data de término é antes do início")
        void shouldThrowWhenEndBeforeStart() {
            LocalDateTime start = LocalDateTime.now().plusDays(2);
            LocalDateTime end = LocalDateTime.now().plusDays(1);
            EventRequestDTO request = buildRequest("Teste", "worship", start, end);

            assertThatThrownBy(() -> eventService.createEvent(request, tenantId, userId))
                    .isInstanceOf(InvalidEventDateException.class)
                    .hasMessageContaining("posterior");
        }

        @Test
        @DisplayName("Deve lançar exceção quando data de início é nula")
        void shouldThrowWhenStartIsNull() {
            EventRequestDTO request = buildRequest("Teste", "worship", null, null);

            assertThatThrownBy(() -> eventService.createEvent(request, tenantId, userId))
                    .isInstanceOf(InvalidEventDateException.class)
                    .hasMessageContaining("obrigatória");
        }
    }

    // ==================== GET / UPDATE / DELETE ====================

    @Nested
    @DisplayName("Busca, atualização e exclusão")
    class GetUpdateDelete {

        @Test
        @DisplayName("Deve retornar evento por ID")
        void shouldGet() {
            when(eventRepository.findByIdAndTenantId(eventId, tenantId)).thenReturn(Optional.of(event));

            EventResponseDTO response = eventService.getEvent(eventId, tenantId);

            assertThat(response.getId()).isEqualTo(eventId);
            assertThat(response.getTitle()).isEqualTo("Culto de Domingo");
        }

        @Test
        @DisplayName("Deve lançar exceção quando evento não encontrado")
        void shouldThrowWhenNotFound() {
            when(eventRepository.findByIdAndTenantId(eventId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> eventService.getEvent(eventId, tenantId))
                    .isInstanceOf(EventNotFoundException.class);
        }

        @Test
        @DisplayName("Deve atualizar evento com sucesso")
        void shouldUpdate() {
            LocalDateTime start = LocalDateTime.now().plusDays(3);
            LocalDateTime end = start.plusHours(2);
            EventRequestDTO request = buildRequest("Culto Atualizado", "conference", start, end);
            when(eventRepository.findByIdAndTenantId(eventId, tenantId)).thenReturn(Optional.of(event));
            when(eventRepository.save(any(Event.class))).thenReturn(event);

            EventResponseDTO response = eventService.updateEvent(eventId, request, tenantId);

            assertThat(response).isNotNull();
            verify(eventRepository).save(event);
        }

        @Test
        @DisplayName("Deve excluir evento")
        void shouldDelete() {
            when(eventRepository.findByIdAndTenantId(eventId, tenantId)).thenReturn(Optional.of(event));

            eventService.deleteEvent(eventId, tenantId);

            verify(eventRepository).delete(event);
        }
    }

    // ==================== LISTAGEM ====================

    @Nested
    @DisplayName("Listagem de eventos")
    class Listing {

        @Test
        @DisplayName("Deve listar eventos paginados")
        void shouldListPaged() {
            Page<Event> page = new PageImpl<>(List.of(event), PageRequest.of(0, 20), 1);
            when(eventRepository.findAllByTenantIdWithFilters(eq(tenantId), any(), any(), any(), any(), any(), any(Pageable.class)))
                    .thenReturn(page);

            EventFilterDTO filter = EventFilterDTO.builder().build();
            PageResponse<EventListResponseDTO> result = eventService.listEvents(filter, tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("Deve listar eventos futuros")
        void shouldListUpcoming() {
            Page<Event> page = new PageImpl<>(List.of(event), PageRequest.of(0, 20), 1);
            when(eventRepository.findUpcoming(eq(tenantId), any(LocalDateTime.class), any(Pageable.class)))
                    .thenReturn(page);

            PageResponse<EventListResponseDTO> result = eventService.listUpcoming(tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
        }

        @Test
        @DisplayName("Deve listar eventos passados")
        void shouldListPast() {
            Page<Event> page = new PageImpl<>(List.of(event), PageRequest.of(0, 20), 1);
            when(eventRepository.findPast(eq(tenantId), any(LocalDateTime.class), any(Pageable.class)))
                    .thenReturn(page);

            PageResponse<EventListResponseDTO> result = eventService.listPast(tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
        }
    }

    // ==================== ESTATÍSTICAS ====================

    @Nested
    @DisplayName("Estatísticas")
    class Statistics {

        @Test
        @DisplayName("Deve calcular estatísticas")
        void shouldCalculateStatistics() {
            when(eventRepository.countByTenantId(tenantId)).thenReturn(10L);
            when(eventRepository.countUpcoming(eq(tenantId), any(LocalDateTime.class))).thenReturn(4L);
            when(eventRepository.countPast(eq(tenantId), any(LocalDateTime.class))).thenReturn(5L);
            when(eventRepository.countByTenantIdAndStatus(tenantId, EventStatus.CANCELLED)).thenReturn(1L);
            when(eventRepository.countGroupedByType(tenantId)).thenReturn(List.of(
                    new Object[]{EventType.WORSHIP, 6L},
                    new Object[]{EventType.MEETING, 4L}
            ));
            when(eventRepository.countGroupedByMonth(eq(tenantId), any(LocalDateTime.class)))
                    .thenReturn(List.of());

            EventStatisticsDTO stats = eventService.getStatistics(tenantId);

            assertThat(stats.getTotalEvents()).isEqualTo(10L);
            assertThat(stats.getUpcomingEvents()).isEqualTo(4L);
            assertThat(stats.getPastEvents()).isEqualTo(5L);
            assertThat(stats.getCancelledEvents()).isEqualTo(1L);
            assertThat(stats.getByType()).hasSize(2);
            assertThat(stats.getByMonth()).hasSize(6);
        }
    }
}
