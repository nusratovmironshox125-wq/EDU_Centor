package uz.educentor.insight.dashboard.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.common.groupreplica.GroupStudent;
import uz.educentor.insight.dashboard.dto.AdminDashboard;
import uz.educentor.insight.dashboard.dto.GroupSummary;
import uz.educentor.insight.dashboard.dto.TeacherDashboard;
import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.risk.service.RiskService;
import uz.educentor.insight.stats.dto.GroupStats;
import uz.educentor.insight.stats.dto.GroupStudentRow;
import uz.educentor.insight.stats.dto.StudentStats;
import uz.educentor.insight.stats.service.StatsService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Builds dashboards from the aggregates and keeps them in Redis. Access is checked before these methods
 * are called; every cache is cleared when an aggregate changes ({@code LiveUpdateNotifier}).
 */
@Component
@RequiredArgsConstructor
public class DashboardCache {

    public static final String ADMIN = "dashboard-admin";
    public static final String TEACHER = "dashboard-teacher";
    public static final String STUDENT = "dashboard-student";
    public static final String PARENT = "dashboard-parent";
    public static final List<String> ALL = List.of(ADMIN, TEACHER, STUDENT, PARENT);

    private static final String ACTIVE = "ACTIVE";
    private static final int TOP_RISK = 10;

    private final StatsService stats;
    private final RiskService risk;
    private final GroupDirectory groups;

    @Cacheable(cacheNames = ADMIN, key = "'center'")
    @Transactional(readOnly = true)
    public AdminDashboard admin() {
        List<GroupRef> active = groups.allGroups().stream().filter(g -> ACTIVE.equals(g.getStatus())).toList();
        List<GroupStats> groupStats = stats.buildGroups(active, true);
        List<GroupStudentRow> rows = groupStats.stream().flatMap(g -> g.rows().stream()).toList();
        BigDecimal totalDebt = rows.stream().map(GroupStudentRow::debt).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int debtors = (int) rows.stream().filter(r -> r.debt() != null && r.debt().signum() > 0)
                .map(GroupStudentRow::studentId).distinct().count();
        List<RiskRow> topRisk = risk.latestOf(active.stream().map(GroupRef::getId).toList()).values().stream()
                .flatMap(m -> m.values().stream())
                .filter(r -> r.level() != RiskLevel.GREEN)
                .sorted(Comparator.comparingInt(RiskRow::score).reversed())
                .limit(TOP_RISK).toList();
        String period = groupStats.isEmpty() ? null : groupStats.getFirst().period();
        int students = (int) groups.enrollmentsWithStatus(GroupStudent.ACTIVE).stream()
                .filter(e -> active.stream().anyMatch(g -> g.getId().equals(e.getId().groupId())))
                .map(e -> e.getId().studentId()).distinct().count();
        return new AdminDashboard(period, students, active.size(),
                average(rows.stream().map(GroupStudentRow::attendancePercent).toList()),
                average(rows.stream().map(GroupStudentRow::averageGrade).toList()),
                merge(groupStats.stream().map(GroupStats::paymentStatusCounts).toList()), totalDebt, debtors,
                merge(groupStats.stream().map(GroupStats::riskCounts).toList()), topRisk,
                groupStats.stream().map(DashboardCache::summary).toList());
    }

    @Cacheable(cacheNames = TEACHER, key = "#teacherId")
    @Transactional(readOnly = true)
    public TeacherDashboard teacher(UUID teacherId) {
        List<GroupRef> own = groups.allGroups().stream()
                .filter(g -> teacherId.equals(g.getTeacherId()) && !"CLOSED".equals(g.getStatus())).toList();
        List<GroupStats> groupStats = stats.buildGroups(own, false);
        List<RiskRow> atRisk = risk.latestOf(own.stream().map(GroupRef::getId).toList()).values().stream()
                .flatMap(m -> m.values().stream())
                .filter(r -> r.level() != RiskLevel.GREEN)
                .sorted(Comparator.comparingInt(RiskRow::score).reversed())
                .toList();
        return new TeacherDashboard(teacherId, groupStats, atRisk);
    }

    @Cacheable(cacheNames = STUDENT, key = "#studentId")
    @Transactional(readOnly = true)
    public StudentStats student(UUID studentId) {
        return stats.buildStudent(studentId, null, true, false);
    }

    @Cacheable(cacheNames = PARENT, key = "#studentId")
    @Transactional(readOnly = true)
    public StudentStats parent(UUID studentId) {
        return stats.buildStudent(studentId, null, true, true);
    }

    private static GroupSummary summary(GroupStats g) {
        return new GroupSummary(g.groupId(), g.name(), g.courseName(), g.students(), g.attendancePercent(),
                g.averageGrade(), g.paymentStatusCounts(), g.riskCounts());
    }

    private static Map<String, Integer> merge(List<Map<String, Integer>> maps) {
        Map<String, Integer> merged = new TreeMap<>();
        maps.forEach(m -> m.forEach((k, v) -> merged.merge(k, v, Integer::sum)));
        return merged;
    }

    private static BigDecimal average(List<BigDecimal> values) {
        List<BigDecimal> present = values.stream().filter(Objects::nonNull).toList();
        return present.isEmpty() ? null : present.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(present.size()), 2, RoundingMode.HALF_UP);
    }
}
