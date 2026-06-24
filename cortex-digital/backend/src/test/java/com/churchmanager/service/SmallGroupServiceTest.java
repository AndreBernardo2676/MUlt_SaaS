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
class SmallGroupServiceTest {

    @Mock private SmallGroupRepository smallGroupRepository;
    @Mock private SmallGroupMemberRepository smallGroupMemberRepository;
    @Mock private MemberRepository memberRepository;

    @InjectMocks private SmallGroupService smallGroupService;

    private UUID tenantId;
    private UUID groupId;
    private UUID memberId;
    private Tenant church;
    private SmallGroup group;
    private Customer member;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        groupId = UUID.randomUUID();
        memberId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        member = Customer.builder()
                .tenant(church)
                .fullName("João Silva")
                .build();
        member.setId(memberId);

        group = SmallGroup.builder()
                .tenant(church)
                .name("Célula Central")
                .description("Célula do centro")
                .meetingDay("monday")
                .capacity(15)
                .status("active")
                .build();
        group.setId(groupId);
        group.setCreatedAt(LocalDateTime.now());
        group.setUpdatedAt(LocalDateTime.now());
    }

    // ==================== CRIAR ====================

    @Nested
    @DisplayName("Criar grupo")
    class CreateGroup {

        @Test
        @DisplayName("deve criar grupo com sucesso")
        void shouldCreateGroup() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder()
                    .name("Célula Central")
                    .description("Descrição")
                    .meetingDay("monday")
                    .meetingTime("19:30")
                    .capacity(20)
                    .status("active")
                    .build();

            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Célula Central")).thenReturn(false);
            when(smallGroupRepository.save(any(SmallGroup.class))).thenAnswer(inv -> {
                SmallGroup g = inv.getArgument(0);
                g.setId(groupId);
                return g;
            });

            SmallGroupResponseDTO response = smallGroupService.createGroup(request, tenantId);

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("Célula Central");
            assertThat(response.getMeetingTime()).isEqualTo("19:30");
            assertThat(response.getMemberCount()).isZero();
            verify(smallGroupRepository).save(any(SmallGroup.class));
        }

        @Test
        @DisplayName("deve lançar exceção para nome duplicado")
        void shouldThrowOnDuplicateName() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder().name("Célula Central").build();
            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Célula Central")).thenReturn(true);

            assertThatThrownBy(() -> smallGroupService.createGroup(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Já existe um grupo");
            verify(smallGroupRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção para líder inválido")
        void shouldThrowOnInvalidLeader() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder()
                    .name("Nova Célula").leaderId(memberId).build();
            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Nova Célula")).thenReturn(false);
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> smallGroupService.createGroup(request, tenantId))
                    .isInstanceOf(InvalidLeaderException.class);
        }

        @Test
        @DisplayName("deve lançar exceção para horário inválido")
        void shouldThrowOnInvalidTime() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder()
                    .name("Nova Célula").meetingTime("25:99").build();
            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCase(tenantId, "Nova Célula")).thenReturn(false);

            assertThatThrownBy(() -> smallGroupService.createGroup(request, tenantId))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Horário");
        }
    }

    // ==================== OBTER / ATUALIZAR / DELETAR ====================

    @Nested
    @DisplayName("Obter, atualizar e deletar grupo")
    class GetUpdateDelete {

        @Test
        @DisplayName("deve obter grupo por ID")
        void shouldGetGroup() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(5L);

            SmallGroupResponseDTO response = smallGroupService.getGroup(groupId, tenantId);

            assertThat(response.getName()).isEqualTo("Célula Central");
            assertThat(response.getMemberCount()).isEqualTo(5L);
        }

        @Test
        @DisplayName("deve lançar exceção quando grupo não encontrado")
        void shouldThrowWhenNotFound() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> smallGroupService.getGroup(groupId, tenantId))
                    .isInstanceOf(SmallGroupNotFoundException.class);
        }

        @Test
        @DisplayName("deve atualizar grupo com sucesso")
        void shouldUpdateGroup() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder()
                    .name("Célula Renovada").status("paused").build();
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, "Célula Renovada", groupId)).thenReturn(false);
            when(smallGroupRepository.save(any(SmallGroup.class))).thenAnswer(inv -> inv.getArgument(0));
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(3L);

            SmallGroupResponseDTO response = smallGroupService.updateGroup(groupId, request, tenantId);

            assertThat(response.getName()).isEqualTo("Célula Renovada");
            assertThat(response.getStatus()).isEqualTo("paused");
        }

        @Test
        @DisplayName("deve lançar exceção ao atualizar para nome duplicado")
        void shouldThrowOnUpdateDuplicateName() {
            SmallGroupRequestDTO request = SmallGroupRequestDTO.builder().name("Outra Célula").build();
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, "Outra Célula", groupId)).thenReturn(true);

            assertThatThrownBy(() -> smallGroupService.updateGroup(groupId, request, tenantId))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("deve deletar grupo e seus membros")
        void shouldDeleteGroup() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));

            smallGroupService.deleteGroup(groupId, tenantId);

            verify(smallGroupMemberRepository).deleteBySmallGroupId(groupId);
            verify(smallGroupRepository).delete(group);
        }
    }

    // ==================== MEMBROS ====================

    @Nested
    @DisplayName("Gestão de membros")
    class MemberManagement {

        @Test
        @DisplayName("deve adicionar membro ao grupo")
        void shouldAddMember() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(false);
            when(smallGroupMemberRepository.save(any(SmallGroupMember.class))).thenAnswer(inv -> {
                SmallGroupMember sgm = inv.getArgument(0);
                sgm.setId(UUID.randomUUID());
                return sgm;
            });

            SmallGroupMemberResponseDTO response = smallGroupService.addMember(groupId, memberId, null, tenantId);

            assertThat(response.getMemberName()).isEqualTo("João Silva");
            verify(smallGroupMemberRepository).save(any(SmallGroupMember.class));
        }

        @Test
        @DisplayName("deve lançar exceção ao adicionar membro duplicado")
        void shouldThrowOnDuplicateMember() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(true);

            assertThatThrownBy(() -> smallGroupService.addMember(groupId, memberId, null, tenantId))
                    .isInstanceOf(MemberAlreadyInGroupException.class);
            verify(smallGroupMemberRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção ao adicionar membro inexistente")
        void shouldThrowOnInvalidMember() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> smallGroupService.addMember(groupId, memberId, null, tenantId))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("deve remover membro do grupo")
        void shouldRemoveMember() {
            SmallGroupMember sgm = SmallGroupMember.builder().smallGroup(group).member(member).build();
            sgm.setId(UUID.randomUUID());
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupMemberRepository.findBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(Optional.of(sgm));

            smallGroupService.removeMember(groupId, memberId, tenantId);

            verify(smallGroupMemberRepository).delete(sgm);
        }

        @Test
        @DisplayName("deve remover liderança ao remover membro que é líder")
        void shouldClearLeadershipWhenRemovingLeader() {
            group.setLeader(member);
            SmallGroupMember sgm = SmallGroupMember.builder().smallGroup(group).member(member).build();
            sgm.setId(UUID.randomUUID());
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupMemberRepository.findBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(Optional.of(sgm));

            smallGroupService.removeMember(groupId, memberId, tenantId);

            assertThat(group.getLeader()).isNull();
            verify(smallGroupRepository).save(group);
            verify(smallGroupMemberRepository).delete(sgm);
        }

        @Test
        @DisplayName("deve lançar exceção ao remover membro que não está no grupo")
        void shouldThrowWhenMemberNotInGroup() {
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupMemberRepository.findBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> smallGroupService.removeMember(groupId, memberId, tenantId))
                    .isInstanceOf(MemberNotInGroupException.class);
        }

        @Test
        @DisplayName("deve listar membros do grupo")
        void shouldListMembers() {
            SmallGroupMember sgm = SmallGroupMember.builder().smallGroup(group).member(member).build();
            sgm.setId(UUID.randomUUID());
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(smallGroupMemberRepository.findAllBySmallGroupId(groupId)).thenReturn(List.of(sgm));

            List<SmallGroupMemberResponseDTO> response = smallGroupService.listMembers(groupId, tenantId);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getMemberName()).isEqualTo("João Silva");
        }
    }

    // ==================== LÍDER ====================

    @Nested
    @DisplayName("Definir líder")
    class SetLeader {

        @Test
        @DisplayName("deve definir líder que já é membro do grupo")
        void shouldSetLeaderExistingMember() {
            SetLeaderDTO request = SetLeaderDTO.builder().memberId(memberId).build();
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(true);
            when(smallGroupRepository.save(any(SmallGroup.class))).thenAnswer(inv -> inv.getArgument(0));
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(2L);

            SmallGroupResponseDTO response = smallGroupService.setLeader(groupId, request, tenantId);

            assertThat(response.getLeaderId()).isEqualTo(memberId);
            assertThat(response.getLeaderName()).isEqualTo("João Silva");
            verify(smallGroupMemberRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve adicionar líder ao grupo se ainda não for membro")
        void shouldAddLeaderAsMember() {
            SetLeaderDTO request = SetLeaderDTO.builder().memberId(memberId).build();
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.existsBySmallGroupIdAndMemberId(groupId, memberId)).thenReturn(false);
            when(smallGroupRepository.save(any(SmallGroup.class))).thenAnswer(inv -> inv.getArgument(0));
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(1L);

            SmallGroupResponseDTO response = smallGroupService.setLeader(groupId, request, tenantId);

            assertThat(response.getLeaderId()).isEqualTo(memberId);
            verify(smallGroupMemberRepository).save(any(SmallGroupMember.class));
        }

        @Test
        @DisplayName("deve lançar exceção para líder inválido")
        void shouldThrowOnInvalidLeader() {
            SetLeaderDTO request = SetLeaderDTO.builder().memberId(memberId).build();
            when(smallGroupRepository.findByIdAndTenantId(groupId, tenantId)).thenReturn(Optional.of(group));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> smallGroupService.setLeader(groupId, request, tenantId))
                    .isInstanceOf(InvalidLeaderException.class);
        }
    }

    // ==================== LISTAGEM / ESTATÍSTICAS ====================

    @Nested
    @DisplayName("Listagem e estatísticas")
    class ListAndStatistics {

        @Test
        @DisplayName("deve listar grupos com filtros")
        void shouldListGroups() {
            SmallGroupFilterDTO filter = SmallGroupFilterDTO.builder().sortBy("name").sortDir("asc").build();
            Page<SmallGroup> pageResult = new PageImpl<>(List.of(group), PageRequest.of(0, 20), 1);
            when(smallGroupRepository.findAllByTenantIdWithFilters(eq(tenantId), isNull(), isNull(), eq(false), isNull(), any(Pageable.class)))
                    .thenReturn(pageResult);
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(4L);

            PageResponse<SmallGroupListResponseDTO> response = smallGroupService.listGroups(filter, tenantId, 0, 20);

            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getContent().get(0).getMemberCount()).isEqualTo(4L);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("deve listar grupos sem líder")
        void shouldListGroupsWithoutLeader() {
            when(smallGroupRepository.findByTenantIdAndLeaderIsNullOrderByNameAsc(tenantId)).thenReturn(List.of(group));
            when(smallGroupMemberRepository.countBySmallGroupId(groupId)).thenReturn(0L);

            List<SmallGroupListResponseDTO> response = smallGroupService.listGroupsWithoutLeader(tenantId);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getName()).isEqualTo("Célula Central");
        }

        @Test
        @DisplayName("deve calcular estatísticas")
        void shouldComputeStatistics() {
            when(smallGroupRepository.countByTenantId(tenantId)).thenReturn(4L);
            when(smallGroupRepository.countByTenantIdAndStatus(tenantId, "active")).thenReturn(3L);
            when(smallGroupRepository.countByTenantIdAndLeaderIsNull(tenantId)).thenReturn(1L);
            when(smallGroupMemberRepository.countTotalMembersInGroups(tenantId)).thenReturn(10L);
            when(smallGroupRepository.countGroupedByStatus(tenantId))
                    .thenReturn(List.of(new Object[]{"active", 3L}, new Object[]{"inactive", 1L}));

            SmallGroupStatisticsDTO stats = smallGroupService.getStatistics(tenantId);

            assertThat(stats.getTotalGroups()).isEqualTo(4L);
            assertThat(stats.getActiveGroups()).isEqualTo(3L);
            assertThat(stats.getGroupsWithoutLeader()).isEqualTo(1L);
            assertThat(stats.getTotalMembersInGroups()).isEqualTo(10L);
            assertThat(stats.getAverageMembersPerGroup()).isEqualTo(2.5);
            assertThat(stats.getByStatus()).hasSize(2);
        }
    }
}
