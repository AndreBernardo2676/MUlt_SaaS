package com.churchmanager.service;

import com.churchmanager.dto.dashboard.*;
import com.churchmanager.entity.Event;
import com.churchmanager.entity.FinancialTransaction;
import com.churchmanager.entity.Member;
import com.churchmanager.entity.MinistryDepartment;
import com.churchmanager.entity.MinistrySchedule;
import com.churchmanager.entity.enums.*;
import com.churchmanager.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final MemberRepository memberRepository;
    private final FinancialTransactionRepository transactionRepository;
    private final EventRepository eventRepository;
    private final SmallGroupRepository smallGroupRepository;
    private final SmallGroupMemberRepository smallGroupMemberRepository;
    private final MinistryDepartmentRepository departmentRepository;
    private final MinistryDepartmentMemberRepository departmentMemberRepository;
    private final MinistryScheduleRepository scheduleRepository;

    private static final Locale PT_BR = new Locale("pt", "BR");

    // ==================== 1. VISÃO GERAL (OVERVIEW) ====================

    @Transactional(readOnly = true)
    public DashboardOverviewDTO getOverview(UUID churchId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.now();
        YearMonth previousMonth = currentMonth.minusMonths(1);

        LocalDateTime monthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = currentMonth.atEndOfMonth().atTime(23, 59, 59);
        LocalDateTime prevMonthStart = previousMonth.atDay(1).atStartOfDay();
        LocalDateTime prevMonthEnd = previousMonth.atEndOfMonth().atTime(23, 59, 59);

        // Membros
        long totalMembers = memberRepository.countByChurchId(churchId);
        long activeMembers = memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.ACTIVE);
        long inactiveMembers = memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.INACTIVE);
        long newMembersThisMonth = memberRepository.countNewMembersByPeriod(churchId, monthStart, monthEnd);
        long newMembersPrevMonth = memberRepository.countNewMembersByPeriod(churchId, prevMonthStart, prevMonthEnd);
        double memberGrowth = calcGrowthPercent(newMembersThisMonth, newMembersPrevMonth);

        // Financeiro
        LocalDate monthStartDate = currentMonth.atDay(1);
        LocalDate monthEndDate = currentMonth.atEndOfMonth();
        BigDecimal incomeMonth = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, monthStartDate, monthEndDate);
        BigDecimal expenseMonth = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, monthStartDate, monthEndDate);
        BigDecimal balanceMonth = incomeMonth.subtract(expenseMonth);

        LocalDate prevMonthStartDate = previousMonth.atDay(1);
        LocalDate prevMonthEndDate = previousMonth.atEndOfMonth();
        BigDecimal incomePrevMonth = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, prevMonthStartDate, prevMonthEndDate);
        double financialGrowth = calcGrowthPercent(incomeMonth, incomePrevMonth);

        // Eventos
        long totalEvents = eventRepository.countByChurchId(churchId);
        LocalDateTime in7Days = now.plusDays(7);
        long upcomingEvents7Days = eventRepository.findEventsInRange(churchId, now, in7Days).size();
        long eventsThisMonth = eventRepository.countUpcoming(churchId, monthStart);

        // Células
        long totalGroups = smallGroupRepository.countByChurchId(churchId);
        long activeGroups = smallGroupRepository.countByChurchIdAndStatus(churchId, "active");
        long membersInGroups = smallGroupMemberRepository.countTotalMembersInGroups(churchId);
        long groupsWithoutLeader = smallGroupRepository.countByChurchIdAndLeaderIsNull(churchId);
        double avgPerGroup = totalGroups > 0 ? roundTwo((double) membersInGroups / totalGroups) : 0.0;

        // Ministérios
        long totalMinistries = departmentRepository.countByChurchId(churchId);
        long activeMinistries = departmentRepository.countByChurchIdAndIsActive(churchId, true);
        long membersInMinistries = departmentMemberRepository.countTotalMembersInDepartments(churchId);
        long upcomingSchedules7Days = scheduleRepository.countUpcoming(churchId, today);

        return DashboardOverviewDTO.builder()
                .totalMembers(totalMembers)
                .activeMembers(activeMembers)
                .inactiveMembers(inactiveMembers)
                .newMembersThisMonth(newMembersThisMonth)
                .memberGrowthPercent(memberGrowth)
                .incomeThisMonth(incomeMonth)
                .expenseThisMonth(expenseMonth)
                .balanceThisMonth(balanceMonth)
                .financialGrowthPercent(financialGrowth)
                .totalEvents(totalEvents)
                .upcomingEvents7Days(upcomingEvents7Days)
                .eventsThisMonth(eventsThisMonth)
                .totalSmallGroups(totalGroups)
                .activeSmallGroups(activeGroups)
                .membersInGroups(membersInGroups)
                .groupsWithoutLeader(groupsWithoutLeader)
                .avgMembersPerGroup(avgPerGroup)
                .totalMinistries(totalMinistries)
                .activeMinistries(activeMinistries)
                .membersInMinistries(membersInMinistries)
                .upcomingSchedules7Days(upcomingSchedules7Days)
                .build();
    }

    // ==================== 2. MÉTRICAS DE CRESCIMENTO ====================

    @Transactional(readOnly = true)
    public GrowthMetricsDTO getGrowthMetrics(UUID churchId) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth previousMonth = currentMonth.minusMonths(1);

        LocalDateTime monthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = currentMonth.atEndOfMonth().atTime(23, 59, 59);
        LocalDateTime prevMonthStart = previousMonth.atDay(1).atStartOfDay();
        LocalDateTime prevMonthEnd = previousMonth.atEndOfMonth().atTime(23, 59, 59);

        // Membros
        long newCurrent = memberRepository.countNewMembersByPeriod(churchId, monthStart, monthEnd);
        long newPrevious = memberRepository.countNewMembersByPeriod(churchId, prevMonthStart, prevMonthEnd);
        double memberGrowth = calcGrowthPercent(newCurrent, newPrevious);

        // Financeiro
        LocalDate monthStartDate = currentMonth.atDay(1);
        LocalDate monthEndDate = currentMonth.atEndOfMonth();
        LocalDate prevMonthStartDate = previousMonth.atDay(1);
        LocalDate prevMonthEndDate = previousMonth.atEndOfMonth();

        BigDecimal incomeCurrent = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, monthStartDate, monthEndDate);
        BigDecimal incomePrevious = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, prevMonthStartDate, prevMonthEndDate);
        BigDecimal expenseCurrent = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, monthStartDate, monthEndDate);
        BigDecimal expensePrevious = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, prevMonthStartDate, prevMonthEndDate);
        double incomeGrowth = calcGrowthPercent(incomeCurrent, incomePrevious);

        // Evolução mensal (últimos 12 meses)
        YearMonth start12 = currentMonth.minusMonths(11);
        LocalDateTime start12DateTime = start12.atDay(1).atStartOfDay();
        LocalDate start12Date = start12.atDay(1);

        // Membros por mês
        Map<String, Long> membersMonthMap = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            membersMonthMap.put(start12.plusMonths(i).toString(), 0L);
        }
        for (Object[] row : memberRepository.countNewMembersGroupedByMonth(churchId, start12DateTime)) {
            String key = String.format("%04d-%02d", toInt(row[0]), toInt(row[1]));
            if (membersMonthMap.containsKey(key)) membersMonthMap.put(key, toLong(row[2]));
        }
        List<GrowthMetricsDTO.MonthlyCount> membersByMonth = membersMonthMap.entrySet().stream()
                .map(e -> {
                    YearMonth ym = YearMonth.parse(e.getKey());
                    return GrowthMetricsDTO.MonthlyCount.builder()
                            .month(e.getKey())
                            .monthLabel(ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR) + "/" + ym.getYear())
                            .count(e.getValue())
                            .build();
                }).collect(Collectors.toList());

        // Financeiro por mês
        Map<String, BigDecimal[]> finMonthMap = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            finMonthMap.put(start12.plusMonths(i).toString(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Object[] row : transactionRepository.sumGroupedByMonth(churchId, start12Date)) {
            String key = String.format("%04d-%02d", toInt(row[0]), toInt(row[1]));
            if (finMonthMap.containsKey(key)) {
                TransactionType type = (TransactionType) row[2];
                BigDecimal amount = toBigDecimal(row[3]);
                BigDecimal[] arr = finMonthMap.get(key);
                if (type == TransactionType.INCOME) arr[0] = arr[0].add(amount);
                else arr[1] = arr[1].add(amount);
            }
        }
        List<GrowthMetricsDTO.MonthlyFinancial> financialByMonth = finMonthMap.entrySet().stream()
                .map(e -> {
                    YearMonth ym = YearMonth.parse(e.getKey());
                    BigDecimal inc = e.getValue()[0];
                    BigDecimal exp = e.getValue()[1];
                    return GrowthMetricsDTO.MonthlyFinancial.builder()
                            .month(e.getKey())
                            .monthLabel(ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR) + "/" + ym.getYear())
                            .income(inc)
                            .expense(exp)
                            .balance(inc.subtract(exp))
                            .build();
                }).collect(Collectors.toList());

        return GrowthMetricsDTO.builder()
                .newMembersCurrentMonth(newCurrent)
                .newMembersPreviousMonth(newPrevious)
                .memberGrowthPercent(memberGrowth)
                .incomeCurrentMonth(incomeCurrent)
                .incomePreviousMonth(incomePrevious)
                .incomeGrowthPercent(incomeGrowth)
                .expenseCurrentMonth(expenseCurrent)
                .expensePreviousMonth(expensePrevious)
                .membersByMonth(membersByMonth)
                .financialByMonth(financialByMonth)
                .build();
    }

    // ==================== 3. RESUMO DE MEMBROS ====================

    @Transactional(readOnly = true)
    public MembersSummaryDTO getMembersSummary(UUID churchId) {
        YearMonth currentMonth = YearMonth.now();
        LocalDateTime monthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = currentMonth.atEndOfMonth().atTime(23, 59, 59);
        YearMonth previousMonth = currentMonth.minusMonths(1);
        LocalDateTime prevMonthStart = previousMonth.atDay(1).atStartOfDay();
        LocalDateTime prevMonthEnd = previousMonth.atEndOfMonth().atTime(23, 59, 59);

        long total = memberRepository.countByChurchId(churchId);
        long active = memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.ACTIVE);
        long inactive = memberRepository.countByChurchIdAndStatus(churchId, MemberStatus.INACTIVE);
        long newThisMonth = memberRepository.countNewMembersByPeriod(churchId, monthStart, monthEnd);
        long newPrevMonth = memberRepository.countNewMembersByPeriod(churchId, prevMonthStart, prevMonthEnd);
        long birthdaysThisMonth = memberRepository.countBirthdaysByMonth(churchId, currentMonth.getMonthValue());
        long withoutGroup = memberRepository.findMembersWithoutGroup(churchId).size();
        long baptized = memberRepository.countByChurchIdAndBaptismDateIsNotNull(churchId);
        double growth = calcGrowthPercent(newThisMonth, newPrevMonth);

        List<MembersSummaryDTO.TypeCount> byType = memberRepository.countByChurchIdGroupByType(churchId).stream()
                .map(row -> MembersSummaryDTO.TypeCount.builder()
                        .type(((MemberType) row[0]).getValue())
                        .count(toLong(row[1]))
                        .build())
                .collect(Collectors.toList());

        List<MembersSummaryDTO.TypeCount> byMarital = memberRepository.countByChurchIdGroupByMaritalStatus(churchId).stream()
                .map(row -> MembersSummaryDTO.TypeCount.builder()
                        .type(row[0] != null ? ((MaritalStatus) row[0]).getValue() : "não informado")
                        .count(toLong(row[1]))
                        .build())
                .collect(Collectors.toList());

        return MembersSummaryDTO.builder()
                .totalMembers(total)
                .activeMembers(active)
                .inactiveMembers(inactive)
                .newMembersThisMonth(newThisMonth)
                .birthdaysThisMonth(birthdaysThisMonth)
                .membersWithoutGroup(withoutGroup)
                .baptizedMembers(baptized)
                .memberGrowthPercent(growth)
                .byType(byType)
                .byMaritalStatus(byMarital)
                .build();
    }

    // ==================== 4. RESUMO FINANCEIRO ====================

    @Transactional(readOnly = true)
    public FinancialSummaryDTO getFinancialSummary(UUID churchId) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth previousMonth = currentMonth.minusMonths(1);

        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate monthEnd = currentMonth.atEndOfMonth();
        LocalDate prevStart = previousMonth.atDay(1);
        LocalDate prevEnd = previousMonth.atEndOfMonth();
        LocalDate yearStart = LocalDate.of(currentMonth.getYear(), 1, 1);
        LocalDate yearEnd = LocalDate.of(currentMonth.getYear(), 12, 31);

        BigDecimal incomeMonth = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, monthStart, monthEnd);
        BigDecimal expenseMonth = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, monthStart, monthEnd);
        BigDecimal incomePrev = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, prevStart, prevEnd);
        BigDecimal expensePrev = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, prevStart, prevEnd);
        BigDecimal incomeYear = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.INCOME, yearStart, yearEnd);
        BigDecimal expenseYear = transactionRepository.sumByTypeAndPeriod(churchId, TransactionType.EXPENSE, yearStart, yearEnd);

        double incomeGrowth = calcGrowthPercent(incomeMonth, incomePrev);
        double expenseGrowth = calcGrowthPercent(expenseMonth, expensePrev);

        // Top categorias do mês
        List<FinancialSummaryDTO.CategoryAmount> topIncome = transactionRepository.sumGroupedByCategory(
                churchId, TransactionType.INCOME, monthStart, monthEnd).stream()
                .limit(5)
                .map(row -> FinancialSummaryDTO.CategoryAmount.builder()
                        .categoryName(row[1] != null ? (String) row[1] : "Sem categoria")
                        .color(row[2] != null ? (String) row[2] : "#ccc")
                        .amount(toBigDecimal(row[3]))
                        .transactionCount(toLong(row[4]))
                        .build())
                .collect(Collectors.toList());

        List<FinancialSummaryDTO.CategoryAmount> topExpense = transactionRepository.sumGroupedByCategory(
                churchId, TransactionType.EXPENSE, monthStart, monthEnd).stream()
                .limit(5)
                .map(row -> FinancialSummaryDTO.CategoryAmount.builder()
                        .categoryName(row[1] != null ? (String) row[1] : "Sem categoria")
                        .color(row[2] != null ? (String) row[2] : "#ccc")
                        .amount(toBigDecimal(row[3]))
                        .transactionCount(toLong(row[4]))
                        .build())
                .collect(Collectors.toList());

        return FinancialSummaryDTO.builder()
                .incomeThisMonth(incomeMonth)
                .expenseThisMonth(expenseMonth)
                .balanceThisMonth(incomeMonth.subtract(expenseMonth))
                .incomePreviousMonth(incomePrev)
                .expensePreviousMonth(expensePrev)
                .balancePreviousMonth(incomePrev.subtract(expensePrev))
                .incomeThisYear(incomeYear)
                .expenseThisYear(expenseYear)
                .balanceThisYear(incomeYear.subtract(expenseYear))
                .incomeGrowthPercent(incomeGrowth)
                .expenseGrowthPercent(expenseGrowth)
                .topIncomeCategories(topIncome)
                .topExpenseCategories(topExpense)
                .build();
    }

    // ==================== 5. RESUMO DE EVENTOS ====================

    @Transactional(readOnly = true)
    public EventsSummaryDTO getEventsSummary(UUID churchId) {
        LocalDateTime now = LocalDateTime.now();
        YearMonth currentMonth = YearMonth.now();
        LocalDateTime monthStart = currentMonth.atDay(1).atStartOfDay();

        long totalEvents = eventRepository.countByChurchId(churchId);
        long upcoming = eventRepository.countUpcoming(churchId, now);
        long past = eventRepository.countPast(churchId, now);
        long cancelled = eventRepository.countByChurchIdAndStatus(churchId, EventStatus.CANCELLED);

        // Eventos no mês
        LocalDateTime in7Days = now.plusDays(7);
        List<Event> next = eventRepository.findEventsInRange(churchId, now, in7Days);

        // Eventos no mês atual (upcoming a partir do início do mês)
        long eventsThisMonth = eventRepository.countUpcoming(churchId, monthStart);

        List<EventsSummaryDTO.UpcomingEvent> nextEvents = next.stream()
                .limit(10)
                .map(e -> EventsSummaryDTO.UpcomingEvent.builder()
                        .id(e.getId())
                        .title(e.getTitle())
                        .eventType(e.getEventType().getValue())
                        .startDatetime(e.getStartDatetime())
                        .location(e.getLocation())
                        .status(e.getStatus().getValue())
                        .build())
                .collect(Collectors.toList());

        return EventsSummaryDTO.builder()
                .totalEvents(totalEvents)
                .upcomingEvents(upcoming)
                .pastEvents(past)
                .cancelledEvents(cancelled)
                .eventsThisMonth(eventsThisMonth)
                .nextEvents(nextEvents)
                .build();
    }

    // ==================== 6. RESUMO DE MINISTÉRIOS ====================

    @Transactional(readOnly = true)
    public MinistriesSummaryDTO getMinistriesSummary(UUID churchId) {
        long totalDepts = departmentRepository.countByChurchId(churchId);
        long activeDepts = departmentRepository.countByChurchIdAndIsActive(churchId, true);
        long deptsWithoutLeader = departmentRepository.countByChurchIdAndLeaderIsNull(churchId);
        long totalMembers = departmentMemberRepository.countTotalMembersInDepartments(churchId);
        long totalSchedules = scheduleRepository.countByChurchId(churchId);
        long upcomingSchedules = scheduleRepository.countUpcoming(churchId, LocalDate.now());
        double avg = totalDepts > 0 ? roundTwo((double) totalMembers / totalDepts) : 0.0;

        // Info por departamento
        Map<UUID, Long> membersByDept = departmentMemberRepository.countMembersGroupedByDepartment(churchId).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> toLong(r[1])));

        List<MinistriesSummaryDTO.DepartmentInfo> departments = departmentRepository.findAllByChurchId(churchId).stream()
                .map(d -> MinistriesSummaryDTO.DepartmentInfo.builder()
                        .name(d.getName())
                        .color(d.getColor())
                        .leaderName(d.getLeader() != null ? d.getLeader().getFullName() : null)
                        .memberCount(membersByDept.getOrDefault(d.getId(), 0L))
                        .isActive(d.getIsActive())
                        .build())
                .sorted(Comparator.comparing(MinistriesSummaryDTO.DepartmentInfo::getMemberCount).reversed())
                .collect(Collectors.toList());

        return MinistriesSummaryDTO.builder()
                .totalDepartments(totalDepts)
                .activeDepartments(activeDepts)
                .totalMembersInDepartments(totalMembers)
                .avgMembersPerDepartment(avg)
                .departmentsWithoutLeader(deptsWithoutLeader)
                .totalSchedules(totalSchedules)
                .upcomingSchedules(upcomingSchedules)
                .departments(departments)
                .build();
    }

    // ==================== 7. RESUMO DE CÉLULAS ====================

    @Transactional(readOnly = true)
    public SmallGroupsSummaryDTO getSmallGroupsSummary(UUID churchId) {
        long totalGroups = smallGroupRepository.countByChurchId(churchId);
        long activeGroups = smallGroupRepository.countByChurchIdAndStatus(churchId, "active");
        long totalMembers = smallGroupMemberRepository.countTotalMembersInGroups(churchId);
        long withoutLeader = smallGroupRepository.countByChurchIdAndLeaderIsNull(churchId);
        double avg = totalGroups > 0 ? roundTwo((double) totalMembers / totalGroups) : 0.0;

        List<SmallGroupsSummaryDTO.StatusCount> byStatus = smallGroupRepository.countGroupedByStatus(churchId).stream()
                .map(row -> SmallGroupsSummaryDTO.StatusCount.builder()
                        .status((String) row[0])
                        .count(toLong(row[1]))
                        .build())
                .collect(Collectors.toList());

        return SmallGroupsSummaryDTO.builder()
                .totalGroups(totalGroups)
                .activeGroups(activeGroups)
                .totalMembersInGroups(totalMembers)
                .avgMembersPerGroup(avg)
                .groupsWithoutLeader(withoutLeader)
                .byStatus(byStatus)
                .build();
    }

    // ==================== 8. ATIVIDADES RECENTES ====================

    @Transactional(readOnly = true)
    public RecentActivityDTO getRecentActivities(UUID churchId) {
        Pageable top5 = PageRequest.of(0, 5);
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        // Últimos membros
        List<RecentActivityDTO.RecentMember> recentMembers = memberRepository.findRecentMembers(churchId, top5).stream()
                .map(m -> RecentActivityDTO.RecentMember.builder()
                        .id(m.getId())
                        .fullName(m.getFullName())
                        .memberType(m.getMemberType() != null ? m.getMemberType().getValue() : null)
                        .status(m.getStatus() != null ? m.getStatus().getValue() : null)
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        // Últimas transações
        List<RecentActivityDTO.RecentTransaction> recentTransactions = transactionRepository.findRecentTransactions(churchId, top5).stream()
                .map(t -> RecentActivityDTO.RecentTransaction.builder()
                        .id(t.getId())
                        .description(t.getDescription())
                        .type(t.getType().getValue())
                        .amount(t.getAmount())
                        .categoryName(t.getCategory() != null ? t.getCategory().getName() : null)
                        .referenceDate(t.getReferenceDate())
                        .createdAt(t.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        // Próximos eventos (7 dias)
        List<RecentActivityDTO.UpcomingEvent> upcomingEvents = eventRepository.findEventsInRange(churchId, now, now.plusDays(7)).stream()
                .limit(5)
                .map(e -> RecentActivityDTO.UpcomingEvent.builder()
                        .id(e.getId())
                        .title(e.getTitle())
                        .eventType(e.getEventType().getValue())
                        .startDatetime(e.getStartDatetime())
                        .location(e.getLocation())
                        .build())
                .collect(Collectors.toList());

        // Próximas escalas (7 dias)
        Pageable topSchedules = PageRequest.of(0, 5);
        List<RecentActivityDTO.UpcomingSchedule> upcomingSchedules = scheduleRepository.findUpcoming(churchId, today, topSchedules).getContent().stream()
                .limit(5)
                .map(s -> RecentActivityDTO.UpcomingSchedule.builder()
                        .id(s.getId())
                        .departmentName(s.getDepartment() != null ? s.getDepartment().getName() : null)
                        .memberName(s.getMember() != null ? s.getMember().getFullName() : null)
                        .role(s.getRole())
                        .scheduledDate(s.getScheduledDate())
                        .build())
                .collect(Collectors.toList());

        return RecentActivityDTO.builder()
                .recentMembers(recentMembers)
                .recentTransactions(recentTransactions)
                .upcomingEvents(upcomingEvents)
                .upcomingSchedules(upcomingSchedules)
                .build();
    }

    // ==================== HELPERS ====================

    private double calcGrowthPercent(long current, long previous) {
        if (previous == 0) return current > 0 ? 100.0 : 0.0;
        return roundTwo(((double) (current - previous) / previous) * 100);
    }

    private double calcGrowthPercent(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return current != null && current.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0;
        }
        return roundTwo(current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue());
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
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

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(o.toString());
    }
}
