package uz.educentor.insight.stats.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;
import uz.educentor.insight.attendance.dto.AttendanceReportRow;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.attendance.service.AttendanceInsightService;
import uz.educentor.insight.config.InsightProperties;
import uz.educentor.insight.grade.dto.GradeStatsRow;
import uz.educentor.insight.grade.service.GradeInsightService;
import uz.educentor.insight.payment.dto.PaymentStatusRow;
import uz.educentor.insight.payment.service.PaymentInsightService;
import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.risk.service.RiskService;
import uz.educentor.insight.stats.dto.AttendanceReport;
import uz.educentor.insight.stats.dto.GroupStats;
import uz.educentor.insight.stats.dto.GroupStudentRow;
import uz.educentor.insight.stats.dto.StudentGroupStats;
import uz.educentor.insight.stats.dto.StudentStats;
import uz.educentor.insight.stats.service.StatsService;
import uz.educentor.insight.video.dto.VideoEngagementRow;
import uz.educentor.insight.video.service.VideoInsightService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final AttendanceInsightService attendance;
    private final GradeInsightService grades;
    private final PaymentInsightService payments;
    private final VideoInsightService videos;
    private final RiskService risk;
    private final GroupDirectory groups;
    private final GroupAccessGuard access;
    private final UserDirectory users;
    private final CurrentUserProvider currentUser;
    private final InsightProperties properties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public GroupStats groupStats(UUID groupId) {
        AuthenticatedUser user = access.assertStaff(groupId);
        return buildGroups(List.of(groups.requireGroup(groupId)), user.hasRole(Role.ADMIN)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentStats studentStats(UUID studentId) {
        AuthenticatedUser user = access.assertCanViewStudent(studentId);
        return switch (user.role()) {
            case ADMIN -> buildStudent(studentId, null, true, true);
            case TEACHER -> buildStudent(studentId, groups.groupIdsOfStudent(studentId).stream()
                    .filter(id -> groups.findGroup(id).map(g -> user.id().equals(g.getTeacherId())).orElse(false))
                    .toList(), false, true);
            case PARENT -> buildStudent(studentId, null, true, true);
            case STUDENT -> buildStudent(studentId, null, true, false);
        };
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceReport attendanceReport(UUID groupId, LocalDate from, LocalDate to) {
        AuthenticatedUser user = currentUser.current();
        YearMonth month = currentMonth();
        LocalDate start = from == null ? month.atDay(1) : from;
        LocalDate end = to == null ? month.atEndOfMonth() : to;
        if (end.isBefore(start)) {
            throw new BusinessException("'to' must not be before 'from'");
        }
        Map<UUID, GroupRef> scope;
        if (groupId != null) {
            access.assertStaff(groupId);
            scope = Map.of(groupId, groups.requireGroup(groupId));
        } else if (user.hasRole(Role.ADMIN)) {
            scope = groups.allGroups().stream().collect(Collectors.toMap(GroupRef::getId, Function.identity()));
        } else {
            throw new AccessDeniedException("Teachers choose one of their groups");
        }
        List<AttendanceStatsRow> totals = attendance.totalsBetween(scope.keySet(), start, end);
        Map<UUID, UserProfile> profiles = users.findAll(totals.stream().map(AttendanceStatsRow::studentId).toList());
        List<AttendanceReportRow> rows = totals.stream()
                .map(t -> new AttendanceReportRow(t.studentId(), name(profiles, t.studentId()), t.groupId(),
                        scope.get(t.groupId()).getName(), t.total(), t.present(), t.late(), t.absent(), t.percent()))
                .sorted(Comparator.comparing(AttendanceReportRow::groupName)
                        .thenComparing(r -> Objects.toString(r.fullName(), "")))
                .toList();
        return new AttendanceReport(groupId, start, end,
                average(rows.stream().map(AttendanceReportRow::percent).toList()), rows);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupStats> buildGroups(Collection<GroupRef> groupRefs, boolean showAmounts) {
        List<UUID> ids = groupRefs.stream().map(GroupRef::getId).toList();
        Data data = load(ids);
        String period = currentMonth().toString();
        List<GroupStats> result = new ArrayList<>();
        for (GroupRef group : groupRefs) {
            List<UUID> studentIds = groups.activeStudentIds(group.getId());
            Map<UUID, UserProfile> profiles = users.findAll(studentIds);
            List<GroupStudentRow> rows = studentIds.stream().map(studentId -> {
                AttendanceStatsRow a = data.attendance(studentId, group.getId());
                GradeStatsRow g = data.grade(studentId, group.getId());
                VideoEngagementRow v = data.video(studentId, group.getId());
                RiskRow r = data.risk(studentId, group.getId());
                List<PaymentStatusRow> charges = data.charges(studentId, group.getId());
                return new GroupStudentRow(studentId, name(profiles, studentId), a == null ? null : a.percent(),
                        a == null ? 0 : a.consecutiveAbsent(), g == null ? null : g.average(),
                        g == null ? null : g.trend(), v == null ? 0 : v.completedCount(),
                        statusOf(charges, period), showAmounts ? debtOf(charges) : null,
                        r == null ? null : r.level(), r == null ? null : r.score());
            }).sorted(Comparator.comparing(row -> Objects.toString(row.fullName(), ""))).toList();
            result.add(new GroupStats(group.getId(), group.getName(), group.getCourseName(), group.getTeacherId(),
                    period, rows.size(), average(rows.stream().map(GroupStudentRow::attendancePercent).toList()),
                    average(rows.stream().map(GroupStudentRow::averageGrade).toList()),
                    count(rows.stream().map(GroupStudentRow::paymentStatus).toList()),
                    count(rows.stream().map(row -> row.riskLevel() == null ? null : row.riskLevel().name())
                            .toList()),
                    rows));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentStats buildStudent(UUID studentId, Collection<UUID> groupIds, boolean showAmounts,
                                     boolean showRisk) {
        Collection<UUID> scope = groupIds == null ? groups.groupIdsOfStudent(studentId) : groupIds;
        Data data = load(scope);
        String period = currentMonth().toString();
        List<StudentGroupStats> rows = new ArrayList<>();
        BigDecimal totalDebt = BigDecimal.ZERO;
        for (UUID groupId : scope) {
            GroupRef group = groups.findGroup(groupId).orElse(null);
            if (group == null) {
                continue;
            }
            AttendanceStatsRow a = data.attendance(studentId, groupId);
            GradeStatsRow g = data.grade(studentId, groupId);
            VideoEngagementRow v = data.video(studentId, groupId);
            RiskRow r = showRisk ? data.risk(studentId, groupId) : null;
            List<PaymentStatusRow> charges = data.charges(studentId, groupId);
            BigDecimal debt = debtOf(charges);
            totalDebt = totalDebt.add(debt);
            rows.add(new StudentGroupStats(groupId, group.getName(), group.getCourseName(),
                    a == null ? null : a.percent(), a == null ? 0 : a.total(), a == null ? 0 : a.present(),
                    a == null ? 0 : a.late(), a == null ? 0 : a.absent(), a == null ? 0 : a.consecutiveAbsent(),
                    g == null ? null : g.average(), g == null ? 0 : g.count(),
                    g == null ? List.of() : g.lastValues(), g == null ? null : g.trend(),
                    v == null ? 0 : v.completedCount(), v == null ? null : v.lastWatchedAt(),
                    statusOf(charges, period), showAmounts ? debt : null,
                    showAmounts ? charges.stream().mapToInt(PaymentStatusRow::overdueDays).max().orElse(0) : null,
                    r == null ? null : r.level(), r == null ? null : r.score()));
        }
        rows.sort(Comparator.comparing(StudentGroupStats::groupName));
        Map<UUID, UserProfile> profiles = users.findAll(List.of(studentId));
        return new StudentStats(studentId, name(profiles, studentId), period, rows,
                showAmounts ? totalDebt : null);
    }

    private Data load(Collection<UUID> groupIds) {
        Set<UUID> ids = Set.copyOf(groupIds);
        return new Data(attendance.statsOfGroups(ids), grades.statsOfGroups(ids), videos.ofGroups(ids),
                risk.latestOf(ids), payments.ofGroups(ids).stream()
                .collect(Collectors.groupingBy(p -> p.studentId() + "/" + p.groupId())));
    }

    private YearMonth currentMonth() {
        return YearMonth.now(clock.withZone(properties.zone()));
    }

    /** Badge of the month; without a charge this month, the latest charge's status. */
    private static String statusOf(List<PaymentStatusRow> charges, String period) {
        return charges.stream().filter(c -> c.period().equals(period)).map(PaymentStatusRow::status).findFirst()
                .orElseGet(() -> charges.isEmpty() ? null : charges.getLast().status());
    }

    private static BigDecimal debtOf(List<PaymentStatusRow> charges) {
        return charges.stream().map(PaymentStatusRow::debt).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal average(List<BigDecimal> values) {
        List<BigDecimal> present = values.stream().filter(Objects::nonNull).toList();
        if (present.isEmpty()) {
            return null;
        }
        return present.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(present.size()), 2, RoundingMode.HALF_UP);
    }

    static Map<String, Integer> count(List<String> values) {
        Map<String, Integer> counts = new TreeMap<>();
        values.stream().filter(Objects::nonNull).forEach(v -> counts.merge(v, 1, Integer::sum));
        return counts;
    }

    private static String name(Map<UUID, UserProfile> profiles, UUID id) {
        UserProfile profile = profiles.get(id);
        return profile == null ? null : profile.getFullName();
    }

    private record Data(Map<UUID, Map<UUID, AttendanceStatsRow>> attendance,
                        Map<UUID, Map<UUID, GradeStatsRow>> grades,
                        Map<UUID, Map<UUID, VideoEngagementRow>> videos,
                        Map<UUID, Map<UUID, RiskRow>> risks,
                        Map<String, List<PaymentStatusRow>> charges) {

        AttendanceStatsRow attendance(UUID student, UUID group) {
            return attendance.getOrDefault(student, Map.of()).get(group);
        }

        GradeStatsRow grade(UUID student, UUID group) {
            return grades.getOrDefault(student, Map.of()).get(group);
        }

        VideoEngagementRow video(UUID student, UUID group) {
            return videos.getOrDefault(student, Map.of()).get(group);
        }

        RiskRow risk(UUID student, UUID group) {
            return risks.getOrDefault(student, Map.of()).get(group);
        }

        List<PaymentStatusRow> charges(UUID student, UUID group) {
            return charges.getOrDefault(student + "/" + group, List.of());
        }
    }
}
