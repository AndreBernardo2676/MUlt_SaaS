package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.entity.*;
import com.churchmanager.entity.enums.ScheduleStatus;
import com.churchmanager.exception.*;
import com.churchmanager.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinistryScheduleServiceTest {

    @Mock private MinistryScheduleRepository scheduleRepository;
    @Mock private MinistryDepartmentRepository departmentRepository;
    @Mock private MinistryDepartmentMemberRepository departmentMemberRepository;
    @Mock private MemberRepository memberRepository;
    @Mock private EventRepository eventRepository;

    @InjectMocks private MinistryScheduleService scheduleService;

    private UUID tenantId;
    private UUID deptId;
    private UUID memberId;
    private UUID scheduleId;
    private Tenant church;
    private MinistryDepartment dept;
    private Customer member;
    private MinistrySchedule schedule;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        deptId = UUID.randomUUID();
        memberId = UUID.randomUUID();
        scheduleId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        member = Customer.builder().tenant(church).fullName("Carlos Lima").build();
        member.setId(memberId);

        dept = MinistryDepartment.builder()
                .tenant(church).name("Mídia").description("Equipe de mídia").isActive(true).build();
        dept.setId(deptId);
        dept.setCreatedAt(LocalDateTime.now());

        schedule = MinistrySchedule.builder()
                .tenant(church)
                .department(dept)
                .member(member)
                .role("Projeção")
                .scheduledDate(LocalDate.now().plusDays(7))
                .status(ScheduleStatus.SCHEDULED)
                .notes("")
                .build();
        schedule.setId(scheduleId);
        schedule.setCreatedAt(LocalDateTime.now());
    }

    // ==================== CRIAR ====================

    @Nested
    @DisplayName("Criar escala")
    class CreateSchedule {

        @Test
        @DisplayName("deve criar escala com sucesso")
        void shouldCreateSchedule() {
            MinistryScheduleRequestDTO request = MinistryScheduleRequestDTO.builder()
                    .departmentId(deptId).memberId(memberId).role("Projeção")
                    .scheduledDate(LocalDate.now().plusDays(7)).build();

            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(true);
            when(scheduleRepository.save(any(MinistrySchedule.class))).thenAnswer(inv -> {
                MinistrySchedule s = inv.getArgument(0);
                s.setId(scheduleId);
                s.setCreatedAt(LocalDateTime.now());
                return s;
            });

            MinistryScheduleResponseDTO response = scheduleService.createSchedule(request, tenantId);

            assertThat(response).isNotNull();
            assertThat(response.getRole()).isEqualTo("Projeção");
            assertThat(response.getMemberName()).isEqualTo("Carlos Lima");
            verify(scheduleRepository).save(any(MinistrySchedule.class));
        }

        @Test
        @DisplayName("deve lançar exceção quando membro não pertence ao departamento")
        void shouldThrowWhenMemberNotInDepartment() {
            MinistryScheduleRequestDTO request = MinistryScheduleRequestDTO.builder()
                    .departmentId(deptId).memberId(memberId).role("Projeção")
                    .scheduledDate(LocalDate.now().plusDays(7)).build();

            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(false);

            assertThatThrownBy(() -> scheduleService.createSchedule(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("não pertence ao departamento");
        }

        @Test
        @DisplayName("deve lançar exceção quando departamento não encontrado")
        void shouldThrowWhenDepartmentNotFound() {
            MinistryScheduleRequestDTO request = MinistryScheduleRequestDTO.builder()
                    .departmentId(deptId).memberId(memberId).scheduledDate(LocalDate.now()).build();
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> scheduleService.createSchedule(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Departamento não encontrado");
        }
    }

    // ==================== OBTER / ATUALIZAR / DELETAR ====================

    @Nested
    @DisplayName("Obter, atualizar e deletar escala")
    class GetUpdateDelete {

        @Test
        @DisplayName("deve obter escala por ID")
        void shouldGetSchedule() {
            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));

            MinistryScheduleResponseDTO response = scheduleService.getSchedule(scheduleId, tenantId);

            assertThat(response.getRole()).isEqualTo("Projeção");
            assertThat(response.getDepartmentName()).isEqualTo("Mídia");
        }

        @Test
        @DisplayName("deve lançar exceção quando escala não encontrada")
        void shouldThrowWhenNotFound() {
            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> scheduleService.getSchedule(scheduleId, tenantId))
                    .isInstanceOf(MinistryScheduleNotFoundException.class);
        }

        @Test
        @DisplayName("deve deletar escala")
        void shouldDeleteSchedule() {
            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));
            scheduleService.deleteSchedule(scheduleId, tenantId);
            verify(scheduleRepository).delete(schedule);
        }
    }

    // ==================== ATRIBUIR / REMOVER ====================

    @Nested
    @DisplayName("Atribuir e remover membros da escala")
    class AssignRemove {

        @Test
        @DisplayName("deve atribuir membro à escala")
        void shouldAssignMember() {
            UUID newMemberId = UUID.randomUUID();
            Customer newMember = Customer.builder().tenant(church).fullName("Ana Costa").build();
            newMember.setId(newMemberId);

            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));
            when(memberRepository.findByIdAndTenantId(newMemberId, tenantId)).thenReturn(Optional.of(newMember));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, newMemberId)).thenReturn(true);
            when(scheduleRepository.save(any(MinistrySchedule.class))).thenAnswer(inv -> inv.getArgument(0));

            MinistryScheduleResponseDTO response = scheduleService.assignMember(scheduleId, newMemberId, tenantId);

            assertThat(response.getMemberName()).isEqualTo("Ana Costa");
        }

        @Test
        @DisplayName("deve lançar exceção ao atribuir membro que não pertence ao departamento")
        void shouldThrowWhenAssigningMemberNotInDept() {
            UUID newMemberId = UUID.randomUUID();
            Customer newMember = Customer.builder().tenant(church).fullName("Ana Costa").build();
            newMember.setId(newMemberId);

            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));
            when(memberRepository.findByIdAndTenantId(newMemberId, tenantId)).thenReturn(Optional.of(newMember));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, newMemberId)).thenReturn(false);

            assertThatThrownBy(() -> scheduleService.assignMember(scheduleId, newMemberId, tenantId))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("deve remover membro da escala (status REPLACED)")
        void shouldRemoveMemberFromSchedule() {
            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));
            when(scheduleRepository.save(any(MinistrySchedule.class))).thenAnswer(inv -> inv.getArgument(0));

            MinistryScheduleResponseDTO response = scheduleService.removeMemberFromSchedule(scheduleId, memberId, tenantId);

            assertThat(response.getStatus()).isEqualTo("replaced");
        }

        @Test
        @DisplayName("deve lançar exceção ao remover membro que não está na escala")
        void shouldThrowWhenRemovingWrongMember() {
            UUID wrongMemberId = UUID.randomUUID();
            when(scheduleRepository.findByIdAndTenantId(scheduleId, tenantId)).thenReturn(Optional.of(schedule));

            assertThatThrownBy(() -> scheduleService.removeMemberFromSchedule(scheduleId, wrongMemberId, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("não está atribuído");
        }
    }

    // ==================== LISTAGEM ====================

    @Nested
    @DisplayName("Listagem")
    class Listing {

        @Test
        @DisplayName("deve listar escalas com filtros")
        void shouldListSchedules() {
            MinistryScheduleFilterDTO filter = MinistryScheduleFilterDTO.builder()
                    .sortBy("scheduledDate").sortDir("desc").build();
            Page<MinistrySchedule> pageResult = new PageImpl<>(List.of(schedule), PageRequest.of(0, 20), 1);
            when(scheduleRepository.findAllByTenantIdWithFilters(eq(tenantId), isNull(), isNull(), isNull(),
                    isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(pageResult);

            PageResponse<MinistryScheduleListResponseDTO> response = scheduleService.listSchedules(filter, tenantId, 0, 20);

            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getContent().get(0).getRole()).isEqualTo("Projeção");
        }

        @Test
        @DisplayName("deve listar escalas por período")
        void shouldListByDateRange() {
            LocalDate start = LocalDate.now();
            LocalDate end = LocalDate.now().plusDays(30);
            when(scheduleRepository.findByDateRange(tenantId, start, end)).thenReturn(List.of(schedule));

            List<MinistryScheduleResponseDTO> response = scheduleService.listByDateRange(tenantId, start, end);

            assertThat(response).hasSize(1);
        }

        @Test
        @DisplayName("deve lançar exceção para datas inválidas no período")
        void shouldThrowOnInvalidDateRange() {
            assertThatThrownBy(() -> scheduleService.listByDateRange(tenantId, null, null))
                    .isInstanceOf(InvalidScheduleDateException.class);
        }

        @Test
        @DisplayName("deve lançar exceção quando data final antes da inicial")
        void shouldThrowWhenEndBeforeStart() {
            LocalDate start = LocalDate.now().plusDays(10);
            LocalDate end = LocalDate.now();
            assertThatThrownBy(() -> scheduleService.listByDateRange(tenantId, start, end))
                    .isInstanceOf(InvalidScheduleDateException.class);
        }
    }
}
