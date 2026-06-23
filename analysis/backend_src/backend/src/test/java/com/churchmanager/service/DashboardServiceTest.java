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

    private UUID churchId;

    @BeforeEach
    void setUp() {
        churchId = UUID.randomUUID();
    }

    // ==================== OVERVIEW ====================

    @Nested
    @DisplayName("Visão Geral")
    class Overview {

        @Test
        @DisplayName("deve retornar overview com todos os KPIs")
        void shouldReturnOverview() {
            // Membros
            when(memberRepository.countByChurchId(churchId)).thenReturn(100L);
            when(memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.ACTIVE)).thenReturn(85L);
            when(memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.INACTIVE)).thenReturn(15L);
            when(memberRepository.countNewMembersByPeriod(eq(churchId), any(), any())).thenReturn(5L, 3L);

            // Financeiro
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(10000), BigDecimal.valueOf(8000));
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(4000));

            // Eventos
            when(eventRepository.countByChurchId(churchId)).thenReturn(20L);
            when(eventRepository.findEventsInRange(eq(churchId), any(), any())).thenReturn(List.of());
            when(eventRepository.countUpcoming(eq(churchId), any())).thenReturn(3L);

            // Células
            when(smallGroupRepository.countByChurchId(churchId)).thenReturn(5L);
            when(smallGroupRepository.countByChurchIdAndStatus(churchId, "active")).thenReturn(4L);
            when(smallGroupMemberRepository.countTotalMembersInGroups(churchId)).thenReturn(40L);
            when(smallGroupRepository.countByChurchIdAndLeaderIsNull(churchId)).thenReturn(1L);

            // Ministérios
            when(departmentRepository.countByChurchId(churchId)).thenReturn(3L);
            when(departmentRepository.countByChurchIdAndIsActive(churchId, true)).thenReturn(3L);
            when(departmentMemberRepository.countTotalMembersInDepartments(churchId)).thenReturn(25L);
            when(scheduleRepository.countUpcoming(eq(churchId), any())).thenReturn(7L);

            DashboardOverviewDTO result = dashboardService.getOverview(churchId);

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
            when(memberRepository.countNewMembersByPeriod(eq(churchId), any(), any())).thenReturn(10L, 8L);

            // Financeiro
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(12000), BigDecimal.valueOf(10000));
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(5000), BigDecimal.valueOf(4000));

            // Evolução mensal
            when(memberRepository.countNewMembersGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(churchId);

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
            when(memberRepository.countNewMembersByPeriod(eq(churchId), any(), any())).thenReturn(5L, 0L);
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(1000), BigDecimal.ZERO);
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.ZERO, BigDecimal.ZERO);
            when(memberRepository.countNewMembersGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(churchId);

            assertThat(result.getMemberGrowthPercent()).isEqualTo(100.0);
            assertThat(result.getIncomeGrowthPercent()).isEqualTo(100.0);
        }

        @Test
        @DisplayName("deve retornar 0% quando ambos os meses são zero")
        void shouldReturn0WhenBothZero() {
            when(memberRepository.countNewMembersByPeriod(eq(churchId), any(), any())).thenReturn(0L, 0L);
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), any(), any(), any()))
                    .thenReturn(BigDecimal.ZERO);
            when(memberRepository.countNewMembersGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());
            when(transactionRepository.sumGroupedByMonth(eq(churchId), any())).thenReturn(Collections.emptyList());

            GrowthMetricsDTO result = dashboardService.getGrowthMetrics(churchId);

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
            when(memberRepository.countByChurchId(churchId)).thenReturn(50L);
            when(memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.ACTIVE)).thenReturn(40L);
            when(memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.INACTIVE)).thenReturn(10L);
            when(memberRepository.countNewMembersByPeriod(eq(churchId), any(), any())).thenReturn(3L, 2L);
            when(memberRepository.countBirthdaysByMonth(eq(churchId), anyInt())).thenReturn(5L);
            when(memberRepository.findMembersWithoutGroup(churchId)).thenReturn(Collections.emptyList());
            when(memberRepository.countByChurchIdAndBaptismDateIsNotNull(churchId)).thenReturn(30L);
            when(memberRepository.countByChurchIdGroupByType(churchId)).thenReturn(Collections.emptyList());
            when(memberRepository.countByChurchIdGroupByMaritalStatus(churchId)).thenReturn(Collections.emptyList());

            MembersSummaryDTO result = dashboardService.getMembersSummary(churchId);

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
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.INCOME), any(), any()))
                    .thenReturn(BigDecimal.valueOf(15000));
            when(transactionRepository.sumByTypeAndPeriod(eq(churchId), eq(TransactionType.EXPENSE), any(), any()))
                    .thenReturn(BigDecimal.valueOf(8000));
            when(transactionRepository.sumGroupedByCategory(eq(churchId), any(), any(), any()))
                    .thenReturn(Collections.emptyList());

            FinancialSummaryDTO result = dashboardService.getFinancialSummary(churchId);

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
            when(eventRepository.countByChurchId(churchId)).thenReturn(25L);
            when(eventRepository.countUpcoming(eq(churchId), any())).thenReturn(10L);
            when(eventRepository.countPast(eq(churchId), any())).thenReturn(12L);
            when(eventRepository.countByChurchIdAndStatus(churchId, EventStatus.CANCELLED)).thenReturn(3L);
            when(eventRepository.findEventsInRange(eq(churchId), any(), any())).thenReturn(Collections.emptyList());

            EventsSummaryDTO result = dashboardService.getEventsSummary(churchId);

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
            when(departmentRepository.countByChurchId(churchId)).thenReturn(4L);
            when(departmentRepository.countByChurchIdAndIsActive(churchId, true)).thenReturn(3L);
            when(departmentRepository.countByChurchIdAndLeaderIsNull(churchId)).thenReturn(1L);
            when(departmentMemberRepository.countTotalMembersInDepartments(churchId)).thenReturn(20L);
            when(scheduleRepository.countByChurchId(churchId)).thenReturn(30L);
            when(scheduleRepository.countUpcoming(eq(churchId), any())).thenReturn(8L);
            when(departmentMemberRepository.countMembersGroupedByDepartment(churchId)).thenReturn(Collections.emptyList());
            when(departmentRepository.findAllByChurchId(churchId)).thenReturn(Collections.emptyList());

            MinistriesSummaryDTO result = dashboardService.getMinistriesSummary(churchId);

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
            when(smallGroupRepository.countByChurchId(churchId)).thenReturn(6L);
            when(smallGroupRepository.countByChurchIdAndStatus(churchId, "active")).thenReturn(5L);
            when(smallGroupMemberRepository.countTotalMembersInGroups(churchId)).thenReturn(30L);
            when(smallGroupRepository.countByChurchIdAndLeaderIsNull(churchId)).thenReturn(2L);
            when(smallGroupRepository.countGroupedByStatus(churchId)).thenReturn(Collections.emptyList());

            SmallGroupsSummaryDTO result = dashboardService.getSmallGroupsSummary(churchId);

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
            when(memberRepository.findRecentMembers(eq(churchId), any(Pageable.class))).thenReturn(Collections.emptyList());
            when(transactionRepository.findRecentTransactions(eq(churchId), any(Pageable.class))).thenReturn(Collections.emptyList());
            when(eventRepository.findEventsInRange(eq(churchId), any(), any())).thenReturn(Collections.emptyList());
            when(scheduleRepository.findUpcoming(eq(churchId), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            RecentActivityDTO result = dashboardService.getRecentActivities(churchId);

            assertThat(result.getRecentMembers()).isEmpty();
            assertThat(result.getRecentTransactions()).isEmpty();
            assertThat(result.getUpcomingEvents()).isEmpty();
            assertThat(result.getUpcomingSchedules()).isEmpty();
        }
    }
}
