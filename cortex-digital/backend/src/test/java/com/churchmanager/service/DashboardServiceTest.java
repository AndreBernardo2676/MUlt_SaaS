package com.churchmanager.service;

import com.churchmanager.dto.dashboard.*;
import com.churchmanager.entity.*;
import com.churchmanager.entity.enums.*;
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

import java.math.BigDecimal;
import java.time.*;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private MemberRepository memberRepository;
    @Mock private FinancialTransactionRepository transactionRepository;
    @Mock private EventRepository eventRepository;
    @Mock private SmallGroupRepository smallGroupRepository;
    @Mock private SmallGroupMemberRepository smallGroupMemberRepository;
    @Mock private MinistryDepartmentRepository departmentRepository;
    @Mock private MinistryDepartmentMemberRepository departmentMemberRepository;
    @Mock private MinistryScheduleRepository scheduleRepository;

    @InjectMocks private DashboardService dashboardService;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    // ==================== OVERVIEW ====================

    @Nested
    @DisplayName("Visão Geral")
    class Overview {

        @Test
        @DisplayName("deve retornar overview com todos os KPIs")
        void shouldReturnOverview() {
            // Membros
            when(memberRepository.countByTenantId(tenantId)).thenReturn(100L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.ACTIVE)).thenReturn(85L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.INACTIVE)).thenReturn(15L);
            when(memberRepository.countNewMembersByPeriod(eq(tenantId), any(), any())).thenReturn(5L, 3L);

            // Financeiro
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(10000), BigDecimal.valueOf(8000));
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(4000));

            // Eventos
            when(eventRepository.countByTenantId(tenantId)).thenReturn(20L);
            when(eventRepository.findEventsInRange(eq(tenantId), any(), any())).thenReturn(List.of());
            when(eventRepository.countUpcoming(eq(tenantId), any())).thenReturn(3L);

            // Células
            when(smallGroupRepository.countByTenantId(tenantId)).thenReturn(5L);
            when(smallGroupRepository.countByTenantIdAndStatus(tenantId, "active")).thenReturn(4L);
            when(smallGroupMemberRepository.countTotalMembersInGroups(tenantId)).thenReturn(40L);
            when(smallGroupRepository.countByTenantIdAndLeaderIsNull(tenantId)).thenReturn(1L);

            // Ministérios
            when(departmentRepository.countByTenantId(tenantId)).thenReturn(3L);
            when(departmentRepository.countByTenantIdAndIsActive(tenantId, true)).thenReturn(3L);
            when(departmentMemberRepository.countTotalMembersInDepartments(tenantId)).thenReturn(25L);
            when(scheduleRepository.countUpcoming(eq(tenantId), any())).thenReturn(7L);

            DashboardOverviewDTO result = dashboardService.getOverview(tenantId);

            assertThat(result.getTotalMembers()).isEqualTo(100L);
            assertThat(result.getActiveMembers()).isEqualTo(85L);
            assertThat(result.getInactiveMembers()).isEqualTo(15L);
            assertThat(result.getNewMembersThisMonth()).isEqualTo(5L);
            assertThat(result.getIncomeThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(10000));
            assertThat(result.getExpenseThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(4000));
            assertThat(result.getBalanceThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(6000));
            assertThat(result.getTotalEvents()).isEqualTo(20L);
            assertThat(result.getTotalSmallGroups()).isEqualTo(5L);
            assertThat(result.getActiveSmallGroups()).isEqualTo(4L);
            assertThat(result.getGroupsWithoutLeader()).isEqualTo(1L);
            assertThat(result.getAvgMembersPerGroup()).isEqualTo(8.0);
            assertThat(result.getTotalMinistries()).isEqualTo(3L);
            assertThat(result.getMembersInMinistries()).isEqualTo(25L);
        }
    }

    // ==================== CRESCIMENTO ====================

    @Nested
    @DisplayName("Métricas de Crescimento")
    class Growth {

        @Test
        @DisplayName("deve calcular métricas de crescimento")
        void shouldCalculateGrowthMetrics() {
            // Membros
            when(memberRepository.countNewMembersByPeriod(eq(tenantId), any(), any())).thenReturn(10L, 8L);

            // Financeiro
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(12000), BigDecimal.valueOf(10000));
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(5000), BigDecimal.valueOf(4000));

            // Evolução mensal
            when(memberRepository.countNewMembersGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(tenantId);

            assertThat(result.getNewMembersCurrentMonth()).isEqualTo(10L);
            assertThat(result.getNewMembersPreviousMonth()).isEqualTo(8L);
            assertThat(result.getMemberGrowthPercent()).isEqualTo(25.0);
            assertThat(result.getIncomeCurrentMonth()).isEqualByComparingTo(BigDecimal.valueOf(12000));
            assertThat(result.getIncomeGrowthPercent()).isEqualTo(20.0);
            assertThat(result.getMembersByMonth()).hasSize(12);
            assertThat(result.getFinancialByMonth()).hasSize(12);
        }

        @Test
        @DisplayName("deve retornar 100% quando mês anterior é zero")
        void shouldReturn100WhenPreviousIsZero() {
            when(memberRepository.countNewMembersByPeriod(eq(tenantId), any(), any())).thenReturn(5L, 0L);
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(1000), BigDecimal.ZERO);
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.ZERO, BigDecimal.ZERO);
            when(memberRepository.countNewMembersGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(tenantId);

            assertThat(result.getMemberGrowthPercent()).isEqualTo(100.0);
            assertThat(result.getIncomeGrowthPercent()).isEqualTo(100.0);
        }

        @Test
        @DisplayName("deve retornar 0% quando ambos os meses são zero")
        void shouldReturn0WhenBothZero() {
            when(memberRepository.countNewMembersByPeriod(eq(tenantId), any(), any())).thenReturn(0L, 0L);
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), any(), any(), any()))
                    .thenReturn(BigDecimal.ZERO);
            when(memberRepository.countNewMembersGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(tenantId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(tenantId);

            assertThat(result.getMemberGrowthPercent()).isEqualTo(0.0);
            assertThat(result.getIncomeGrowthPercent()).isEqualTo(0.0);
        }
    }

    // ==================== MEMBROS ====================

    @Nested
    @DisplayName("Resumo de Membros")
    class MembersSummary {

        @Test
        @DisplayName("deve retornar resumo de membros completo")
        void shouldReturnMembersSummary() {
            when(memberRepository.countByTenantId(tenantId)).thenReturn(50L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.ACTIVE)).thenReturn(40L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.INACTIVE)).thenReturn(10L);
            when(memberRepository.countNewMembersByPeriod(eq(tenantId), any(), any())).thenReturn(3L, 2L);
            when(memberRepository.countBirthdaysByMonth(eq(tenantId), anyInt())).thenReturn(5L);
            when(memberRepository.findMembersWithoutGroup(tenantId)).thenReturn(Collections.emptyList());
            when(memberRepository.countByTenantIdAndBaptismDateIsNotNull(tenantId)).thenReturn(30L);
            when(memberRepository.countByTenantIdGroupByType(tenantId)).thenReturn(Collections.emptyList());
            when(memberRepository.countByTenantIdGroupByMaritalStatus(tenantId)).thenReturn(Collections.emptyList());

            MembersSummaryDTO result = dashboardService.getMembersSummary(tenantId);

            assertThat(result.getTotalMembers()).isEqualTo(50L);
            assertThat(result.getActiveMembers()).isEqualTo(40L);
            assertThat(result.getBirthdaysThisMonth()).isEqualTo(5L);
            assertThat(result.getBaptizedMembers()).isEqualTo(30L);
        }
    }

    // ==================== FINANCEIRO ====================

    @Nested
    @DisplayName("Resumo Financeiro")
    class FinancialSummary {

        @Test
        @DisplayName("deve retornar resumo financeiro completo")
        void shouldReturnFinancialSummary() {
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(15000));
            when(transactionRepository.sumByTypeAndPeriod(eq(tenantId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(8000));
            when(transactionRepository.sumGroupedByCategory(eq(tenantId), any(), any(), any()))
                    .thenReturn(Collections.emptyList());

            FinancialSummaryDTO result = dashboardService.getFinancialSummary(tenantId);

            assertThat(result.getIncomeThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(15000));
            assertThat(result.getExpenseThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(8000));
            assertThat(result.getBalanceThisMonth()).isEqualByComparingTo(BigDecimal.valueOf(7000));
        }
    }

    // ==================== EVENTOS ====================

    @Nested
    @DisplayName("Resumo de Eventos")
    class EventsSummary {

        @Test
        @DisplayName("deve retornar resumo de eventos")
        void shouldReturnEventsSummary() {
            when(eventRepository.countByTenantId(tenantId)).thenReturn(25L);
            when(eventRepository.countUpcoming(eq(tenantId), any())).thenReturn(10L);
            when(eventRepository.countPast(eq(tenantId), any())).thenReturn(12L);
            when(eventRepository.countByTenantIdAndStatus(tenantId, EventStatus.CANCELLED)).thenReturn(3L);
            when(eventRepository.findEventsInRange(eq(tenantId), any(), any())).thenReturn(Collections.emptyList());

            EventsSummaryDTO result = dashboardService.getEventsSummary(tenantId);

            assertThat(result.getTotalEvents()).isEqualTo(25L);
            assertThat(result.getUpcomingEvents()).isEqualTo(10L);
            assertThat(result.getPastEvents()).isEqualTo(12L);
            assertThat(result.getCancelledEvents()).isEqualTo(3L);
            assertThat(result.getNextEvents()).isEmpty();
        }
    }

    // ==================== MINISTÉRIOS ====================

    @Nested
    @DisplayName("Resumo de Ministérios")
    class MinistriesSummary {

        @Test
        @DisplayName("deve retornar resumo de ministérios")
        void shouldReturnMinistriesSummary() {
            when(departmentRepository.countByTenantId(tenantId)).thenReturn(4L);
            when(departmentRepository.countByTenantIdAndIsActive(tenantId, true)).thenReturn(3L);
            when(departmentRepository.countByTenantIdAndLeaderIsNull(tenantId)).thenReturn(1L);
            when(departmentMemberRepository.countTotalMembersInDepartments(tenantId)).thenReturn(20L);
            when(scheduleRepository.countByTenantId(tenantId)).thenReturn(30L);
            when(scheduleRepository.countUpcoming(eq(tenantId), any())).thenReturn(8L);
            when(departmentMemberRepository.countMembersGroupedByDepartment(tenantId)).thenReturn(Collections.emptyList());
            when(departmentRepository.findAllByTenantId(tenantId)).thenReturn(Collections.emptyList());

            MinistriesSummaryDTO result = dashboardService.getMinistriesSummary(tenantId);

            assertThat(result.getTotalDepartments()).isEqualTo(4L);
            assertThat(result.getActiveDepartments()).isEqualTo(3L);
            assertThat(result.getTotalMembersInDepartments()).isEqualTo(20L);
            assertThat(result.getAvgMembersPerDepartment()).isEqualTo(5.0);
            assertThat(result.getTotalSchedules()).isEqualTo(30L);
        }
    }

    // ==================== CÉLULAS ====================

    @Nested
    @DisplayName("Resumo de Células")
    class SmallGroupsSummary {

        @Test
        @DisplayName("deve retornar resumo de células")
        void shouldReturnSmallGroupsSummary() {
            when(smallGroupRepository.countByTenantId(tenantId)).thenReturn(6L);
            when(smallGroupRepository.countByTenantIdAndStatus(tenantId, "active")).thenReturn(5L);
            when(smallGroupMemberRepository.countTotalMembersInGroups(tenantId)).thenReturn(30L);
            when(smallGroupRepository.countByTenantIdAndLeaderIsNull(tenantId)).thenReturn(2L);
            when(smallGroupRepository.countGroupedByStatus(tenantId)).thenReturn(Collections.emptyList());

            SmallGroupsSummaryDTO result = dashboardService.getSmallGroupsSummary(tenantId);

            assertThat(result.getTotalGroups()).isEqualTo(6L);
            assertThat(result.getActiveGroups()).isEqualTo(5L);
            assertThat(result.getTotalMembersInGroups()).isEqualTo(30L);
            assertThat(result.getAvgMembersPerGroup()).isEqualTo(5.0);
            assertThat(result.getGroupsWithoutLeader()).isEqualTo(2L);
        }
    }

    // ==================== ATIVIDADES ====================

    @Nested
    @DisplayName("Atividades Recentes")
    class RecentActivities {

        @Test
        @DisplayName("deve retornar atividades recentes")
        void shouldReturnRecentActivities() {
            when(memberRepository.findRecentMembers(eq(tenantId), any(Pageable.class))).thenReturn(Collections.emptyList());
            when(transactionRepository.findRecentTransactions(eq(tenantId), any(Pageable.class))).thenReturn(Collections.emptyList());
            when(eventRepository.findEventsInRange(eq(tenantId), any(), any())).thenReturn(Collections.emptyList());
            when(scheduleRepository.findUpcoming(eq(tenantId), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            RecentActivityDTO result = dashboardService.getRecentActivities(tenantId);

            assertThat(result.getRecentMembers()).isEmpty();
            assertThat(result.getRecentTransactions()).isEmpty();
            assertThat(result.getUpcomingEvents()).isEmpty();
            assertThat(result.getUpcomingSchedules()).isEmpty();
        }
    }
}
