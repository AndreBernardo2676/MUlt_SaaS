package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.ministry.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.Customer;
import com.churchmanager.entity.MinistryDepartment;
import com.churchmanager.entity.MinistryDepartmentMember;
import com.churchmanager.exception.*;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.MinistryDepartmentMemberRepository;
import com.churchmanager.repository.MinistryDepartmentRepository;
import com.churchmanager.repository.MinistryScheduleRepository;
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
class MinistryDepartmentServiceTest {

    @Mock private MinistryDepartmentRepository departmentRepository;
    @Mock private MinistryDepartmentMemberRepository departmentMemberRepository;
    @Mock private MinistryScheduleRepository scheduleRepository;
    @Mock private MemberRepository memberRepository;

    @InjectMocks private MinistryDepartmentService departmentService;

    private UUID tenantId;
    private UUID deptId;
    private UUID memberId;
    private Tenant church;
    private MinistryDepartment dept;
    private Customer member;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        deptId = UUID.randomUUID();
        memberId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        member = Customer.builder()
                .tenant(church)
                .fullName("Maria Silva")
                .build();
        member.setId(memberId);

        dept = MinistryDepartment.builder()
                .tenant(church)
                .name("Louvor")
                .description("Ministério de louvor")
                .color("#3b82f6")
                .icon("music")
                .isActive(true)
                .build();
        dept.setId(deptId);
        dept.setCreatedAt(LocalDateTime.now());
    }

    // ==================== CRIAR ====================

    @Nested
    @DisplayName("Criar departamento")
    class CreateDepartment {

        @Test
        @DisplayName("deve criar departamento com sucesso")
        void shouldCreateDepartment() {
            MinistryDepartmentRequestDTO request = MinistryDepartmentRequestDTO.builder()
                    .name("Louvor").description("Ministério de louvor").color("#ff0000").icon("music").build();

            when(departmentRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Louvor")).thenReturn(false);
            when(departmentRepository.save(any(MinistryDepartment.class))).thenAnswer(inv -> {
                MinistryDepartment d = inv.getArgument(0);
                d.setId(deptId);
                d.setCreatedAt(LocalDateTime.now());
                return d;
            });

            MinistryDepartmentResponseDTO response = departmentService.createDepartment(request, tenantId);

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("Louvor");
            assertThat(response.getColor()).isEqualTo("#ff0000");
            verify(departmentRepository).save(any(MinistryDepartment.class));
        }

        @Test
        @DisplayName("deve lançar exceção para nome duplicado")
        void shouldThrowOnDuplicateName() {
            MinistryDepartmentRequestDTO request = MinistryDepartmentRequestDTO.builder().name("Louvor").build();
            when(departmentRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Louvor")).thenReturn(true);

            assertThatThrownBy(() -> departmentService.createDepartment(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Já existe um departamento");
        }

        @Test
        @DisplayName("deve lançar exceção para líder inválido")
        void shouldThrowOnInvalidLeader() {
            MinistryDepartmentRequestDTO request = MinistryDepartmentRequestDTO.builder()
                    .name("Novo Dept").leaderId(memberId).build();
            when(departmentRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Novo Dept")).thenReturn(false);
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> departmentService.createDepartment(request, tenantId))
                    .isInstanceOf(InvalidLeaderException.class);
        }
    }

    // ==================== OBTER / ATUALIZAR / DELETAR ====================

    @Nested
    @DisplayName("Obter, atualizar e deletar departamento")
    class GetUpdateDelete {

        @Test
        @DisplayName("deve obter departamento por ID")
        void shouldGetDepartment() {
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(departmentMemberRepository.countByDepartmentId(deptId)).thenReturn(5L);

            MinistryDepartmentResponseDTO response = departmentService.getDepartment(deptId, tenantId);

            assertThat(response.getName()).isEqualTo("Louvor");
            assertThat(response.getMemberCount()).isEqualTo(5L);
        }

        @Test
        @DisplayName("deve lançar exceção quando não encontrado")
        void shouldThrowWhenNotFound() {
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> departmentService.getDepartment(deptId, tenantId))
                    .isInstanceOf(MinistryDepartmentNotFoundException.class);
        }

        @Test
        @DisplayName("deve atualizar departamento com sucesso")
        void shouldUpdateDepartment() {
            MinistryDepartmentRequestDTO request = MinistryDepartmentRequestDTO.builder()
                    .name("Louvor Renovado").isActive(false).build();
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(departmentRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, "Louvor Renovado", deptId)).thenReturn(false);
            when(departmentRepository.save(any(MinistryDepartment.class))).thenAnswer(inv -> inv.getArgument(0));
            when(departmentMemberRepository.countByDepartmentId(deptId)).thenReturn(3L);

            MinistryDepartmentResponseDTO response = departmentService.updateDepartment(deptId, request, tenantId);

            assertThat(response.getName()).isEqualTo("Louvor Renovado");
            assertThat(response.getIsActive()).isFalse();
        }

        @Test
        @DisplayName("deve deletar departamento e seus membros")
        void shouldDeleteDepartment() {
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));

            departmentService.deleteDepartment(deptId, tenantId);

            verify(departmentMemberRepository).deleteByDepartmentId(deptId);
            verify(departmentRepository).delete(dept);
        }
    }

    // ==================== MEMBROS ====================

    @Nested
    @DisplayName("Gestão de membros do departamento")
    class MemberManagement {

        @Test
        @DisplayName("deve adicionar membro ao departamento")
        void shouldAddMember() {
            AddMemberToMinistryDTO request = AddMemberToMinistryDTO.builder().rolePosition("Vocal").build();
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(false);
            when(departmentMemberRepository.save(any(MinistryDepartmentMember.class))).thenAnswer(inv -> {
                MinistryDepartmentMember mdm = inv.getArgument(0);
                mdm.setId(UUID.randomUUID());
                return mdm;
            });

            MinistryDepartmentMemberResponseDTO response = departmentService.addMember(deptId, memberId, request, tenantId);

            assertThat(response.getMemberName()).isEqualTo("Maria Silva");
            assertThat(response.getRolePosition()).isEqualTo("Vocal");
        }

        @Test
        @DisplayName("deve lançar exceção ao adicionar membro duplicado")
        void shouldThrowOnDuplicateMember() {
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(true);

            assertThatThrownBy(() -> departmentService.addMember(deptId, memberId, null, tenantId))
                    .isInstanceOf(MemberAlreadyInMinistryException.class);
        }

        @Test
        @DisplayName("deve remover membro do departamento")
        void shouldRemoveMember() {
            MinistryDepartmentMember mdm = MinistryDepartmentMember.builder()
                    .department(dept).member(member).build();
            mdm.setId(UUID.randomUUID());
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(departmentMemberRepository.findByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(Optional.of(mdm));

            departmentService.removeMember(deptId, memberId, tenantId);

            verify(departmentMemberRepository).delete(mdm);
        }

        @Test
        @DisplayName("deve remover liderança ao remover membro que é líder")
        void shouldClearLeadershipWhenRemovingLeader() {
            dept.setLeader(member);
            MinistryDepartmentMember mdm = MinistryDepartmentMember.builder()
                    .department(dept).member(member).build();
            mdm.setId(UUID.randomUUID());
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(departmentMemberRepository.findByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(Optional.of(mdm));

            departmentService.removeMember(deptId, memberId, tenantId);

            assertThat(dept.getLeader()).isNull();
            verify(departmentRepository).save(dept);
        }

        @Test
        @DisplayName("deve lançar exceção ao remover membro que não está no departamento")
        void shouldThrowWhenMemberNotInDepartment() {
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(departmentMemberRepository.findByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> departmentService.removeMember(deptId, memberId, tenantId))
                    .isInstanceOf(MemberNotInMinistryException.class);
        }
    }

    // ==================== LÍDER ====================

    @Nested
    @DisplayName("Definir líder")
    class SetLeader {

        @Test
        @DisplayName("deve definir líder que já é membro")
        void shouldSetLeaderExistingMember() {
            SetMinistryLeaderDTO request = SetMinistryLeaderDTO.builder().memberId(memberId).build();
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(true);
            when(departmentRepository.save(any(MinistryDepartment.class))).thenAnswer(inv -> inv.getArgument(0));
            when(departmentMemberRepository.countByDepartmentId(deptId)).thenReturn(2L);

            MinistryDepartmentResponseDTO response = departmentService.setLeader(deptId, request, tenantId);

            assertThat(response.getLeaderId()).isEqualTo(memberId);
            verify(departmentMemberRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve adicionar líder ao departamento automaticamente")
        void shouldAddLeaderAsMember() {
            SetMinistryLeaderDTO request = SetMinistryLeaderDTO.builder().memberId(memberId).build();
            when(departmentRepository.findByIdAndTenantId(deptId, tenantId)).thenReturn(Optional.of(dept));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(departmentMemberRepository.existsByDepartmentIdAndMemberId(deptId, memberId)).thenReturn(false);
            when(departmentRepository.save(any(MinistryDepartment.class))).thenAnswer(inv -> inv.getArgument(0));
            when(departmentMemberRepository.countByDepartmentId(deptId)).thenReturn(1L);

            MinistryDepartmentResponseDTO response = departmentService.setLeader(deptId, request, tenantId);

            assertThat(response.getLeaderId()).isEqualTo(memberId);
            verify(departmentMemberRepository).save(any(MinistryDepartmentMember.class));
        }
    }

    // ==================== ESTATÍSTICAS ====================

    @Nested
    @DisplayName("Estatísticas")
    class Statistics {

        @Test
        @DisplayName("deve calcular estatísticas")
        void shouldComputeStatistics() {
            when(departmentRepository.countByTenantId(tenantId)).thenReturn(3L);
            when(departmentRepository.countByTenantIdAndIsActive(tenantId, true)).thenReturn(2L);
            when(departmentRepository.countByTenantIdAndLeaderIsNull(tenantId)).thenReturn(1L);
            when(departmentMemberRepository.countTotalMembersInDepartments(tenantId)).thenReturn(9L);
            when(scheduleRepository.countByTenantId(tenantId)).thenReturn(15L);
            when(scheduleRepository.countUpcoming(tenantId, java.time.LocalDate.now())).thenReturn(5L);
            Object[] memberRow = {deptId, 9L};
            List<Object[]> memberCounts = java.util.Collections.singletonList(memberRow);
            when(departmentMemberRepository.countMembersGroupedByDepartment(tenantId)).thenReturn(memberCounts);
            Object[] scheduleRow = {deptId, 15L};
            List<Object[]> scheduleCounts = java.util.Collections.singletonList(scheduleRow);
            when(scheduleRepository.countSchedulesGroupedByDepartment(tenantId)).thenReturn(scheduleCounts);
            when(departmentRepository.findAllByTenantId(tenantId)).thenReturn(List.of(dept));

            MinistryStatisticsDTO stats = departmentService.getStatistics(tenantId);

            assertThat(stats.getTotalDepartments()).isEqualTo(3L);
            assertThat(stats.getActiveDepartments()).isEqualTo(2L);
            assertThat(stats.getTotalMembersInDepartments()).isEqualTo(9L);
            assertThat(stats.getAverageMembersPerDepartment()).isEqualTo(3.0);
            assertThat(stats.getTotalSchedules()).isEqualTo(15L);
            assertThat(stats.getByDepartment()).hasSize(1);
        }
    }
}
