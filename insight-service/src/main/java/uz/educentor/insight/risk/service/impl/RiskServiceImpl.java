package uz.educentor.insight.risk.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.common.groupreplica.GroupStudent;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;
import uz.educentor.insight.assignment.service.AssignmentInsightService;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.attendance.service.AttendanceInsightService;
import uz.educentor.insight.config.InsightProperties;
import uz.educentor.insight.domain.risk.RiskAssessment;
import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.domain.risk.RiskScoreCalculator;
import uz.educentor.insight.grade.dto.GradeStatsRow;
import uz.educentor.insight.grade.service.GradeInsightService;
import uz.educentor.insight.messaging.InsightEventPublisher;
import uz.educentor.insight.payment.dto.PaymentStatusRow;
import uz.educentor.insight.payment.service.PaymentInsightService;
import uz.educentor.insight.realtime.InsightDataChanged;
import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.risk.dto.RiskRunResult;
import uz.educentor.insight.risk.repository.RiskScoreRepository;
import uz.educentor.insight.risk.service.RiskService;
import uz.educentor.insight.video.dto.VideoEngagementRow;
import uz.educentor.insight.video.service.VideoInsightService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiskServiceImpl implements RiskService {

    private static final String ACTIVE_GROUP = "ACTIVE";
    private static final String OVERDUE = "OVERDUE";

    private final RiskScoreRepository repository;
    private final RiskScoreCalculator calculator;
    private final AttendanceInsightService attendance;
    private final GradeInsightService grades;
    private final AssignmentInsightService assignments;
    private final PaymentInsightService payments;
    private final VideoInsightService videos;
    private final GroupDirectory groups;
    private final GroupAccessGuard access;
    private final UserDirectory users;
    private final CurrentUserProvider currentUser;
    private final InsightEventPublisher events;
    private final ApplicationEventPublisher applicationEvents;
    private final InsightProperties properties;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Override
    public RiskRunResult calculate(boolean weeklyReport) {
        LocalDate today = LocalDate.now(clock.withZone(properties.zone()));
        LocalDate week = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Map<UUID, GroupRef> activeGroups = groups.allGroups().stream()
                .filter(g -> ACTIVE_GROUP.equals(g.getStatus()))
                .collect(Collectors.toMap(GroupRef::getId, Function.identity()));
        int calculated = 0;
        int changed = 0;
        for (GroupStudent enrollment : groups.enrollmentsWithStatus(GroupStudent.ACTIVE)) {
            GroupRef group = activeGroups.get(enrollment.getId().groupId());
            if (group == null) {
                continue;
            }
            try {
                Boolean levelChanged = transactions.execute(status ->
                        scoreOne(enrollment, group, today, week, weeklyReport));
                calculated++;
                if (Boolean.TRUE.equals(levelChanged)) {
                    changed++;
                }
            } catch (RuntimeException ex) {
                log.error("Risk calculation failed for student {} in group {}", enrollment.getId().studentId(),
                        group.getId(), ex);
            }
        }
        applicationEvents.publishEvent(InsightDataChanged.everything("risk"));
        log.info("Risk radar for week {}: {} scored, {} level changes", week, calculated, changed);
        return new RiskRunResult(week, calculated, changed);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RiskRow> students(RiskLevel level, UUID groupId) {
        Collection<UUID> scope = visibleGroups(groupId);
        return named(repository.latest(scope).stream()
                .filter(row -> level == null || row.level() == level)
                .sorted(Comparator.comparingInt(RiskRow::score).reversed())
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RiskRow> history(UUID studentId) {
        AuthenticatedUser user = access.assertCanViewStudent(studentId);
        Set<UUID> allowed = user.hasRole(Role.ADMIN) ? null : teacherGroupIds(user.id());
        return named(repository.history(studentId).stream()
                .filter(row -> allowed == null || allowed.contains(row.groupId()))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Map<UUID, RiskRow>> latestOf(Collection<UUID> groupIds) {
        Map<UUID, Map<UUID, RiskRow>> result = new HashMap<>();
        // Named, so dashboards show who is at risk without another lookup.
        named(repository.latest(groupIds)).forEach(row ->
                result.computeIfAbsent(row.studentId(), k -> new HashMap<>()).put(row.groupId(), row));
        return result;
    }

    private boolean scoreOne(GroupStudent enrollment, GroupRef group, LocalDate today, LocalDate week,
                             boolean weeklyReport) {
        UUID studentId = enrollment.getId().studentId();
        UUID groupId = group.getId();
        Instant now = Instant.now(clock);
        Instant since = enrollment.getJoinedAt() == null ? Instant.EPOCH
                : enrollment.getJoinedAt().atStartOfDay(properties.zone()).toInstant();
        List<PaymentStatusRow> charges = payments.ofStudent(studentId).stream()
                .filter(c -> c.groupId().equals(groupId)).toList();
        VideoEngagementRow video = videos.ofGroups(List.of(groupId))
                .getOrDefault(studentId, Map.of()).get(groupId);

        RiskContext context = new RiskContext(today, attendance.marks(studentId, groupId),
                grades.valuesOldestFirst(studentId, groupId),
                charges.stream().filter(c -> OVERDUE.equals(c.status())).mapToInt(PaymentStatusRow::overdueDays)
                        .max().orElse(0),
                videos.groupHasActivity(groupId),
                video == null || video.lastWatchedAt() == null ? null
                        : LocalDate.ofInstant(video.lastWatchedAt(), properties.zone()),
                assignments.overdueUnsubmitted(studentId, groupId, since, now,
                        grades.gradedAssignments(studentId, groupId)));
        RiskAssessment assessment = calculator.assess(context);

        RiskLevel previous = repository.levelUpTo(studentId, groupId, week).orElse(null);
        UUID scoreId = repository.save(studentId, groupId, week, assessment, now);
        boolean changed = assessment.level() != Objects.requireNonNullElse(previous, RiskLevel.GREEN);
        if (changed) {
            events.riskLevelChanged(scoreId, new InsightEventPublisher.RiskChangedPayload(studentId, groupId,
                    group.getName(), group.getTeacherId(), week, previous == null ? null : previous.name(),
                    assessment.level().name(), assessment.score(), assessment.reasons()));
        }
        if (weeklyReport) {
            events.weeklyReportReady(scoreId, weeklyReport(studentId, group, week, charges, today, assessment));
        }
        return changed;
    }

    private InsightEventPublisher.WeeklyReportPayload weeklyReport(UUID studentId, GroupRef group, LocalDate week,
                                                                   List<PaymentStatusRow> charges, LocalDate today,
                                                                   RiskAssessment assessment) {
        String period = YearMonth.from(today).toString();
        String paymentStatus = charges.stream().filter(c -> c.period().equals(period))
                .map(PaymentStatusRow::status).findFirst().orElse(null);
        BigDecimal debt = charges.stream().map(PaymentStatusRow::debt).reduce(BigDecimal.ZERO, BigDecimal::add);
        AttendanceStatsRow attendanceStats = attendance.stats(studentId, group.getId()).orElse(null);
        GradeStatsRow gradeStats = grades.stats(studentId, group.getId()).orElse(null);
        return new InsightEventPublisher.WeeklyReportPayload(studentId, group.getId(), group.getName(), week,
                attendanceStats == null ? null : attendanceStats.percent(),
                gradeStats == null ? null : gradeStats.average(), paymentStatus, debt, assessment.level().name(),
                assessment.score());
    }

    /** Null means every group (admin). */
    private Collection<UUID> visibleGroups(UUID groupId) {
        AuthenticatedUser user = currentUser.current();
        if (groupId != null) {
            access.assertStaff(groupId);
            return List.of(groupId);
        }
        if (user.hasRole(Role.ADMIN)) {
            return null;
        }
        if (!user.hasRole(Role.TEACHER)) {
            throw new AccessDeniedException("Only staff can see the risk radar");
        }
        return teacherGroupIds(user.id());
    }

    private Set<UUID> teacherGroupIds(UUID teacherId) {
        return groups.allGroups().stream().filter(g -> teacherId.equals(g.getTeacherId())).map(GroupRef::getId)
                .collect(Collectors.toSet());
    }

    private List<RiskRow> named(List<RiskRow> rows) {
        Map<UUID, UserProfile> profiles = users.findAll(rows.stream().map(RiskRow::studentId).distinct().toList());
        Map<UUID, String> groupNames = groups.allGroups().stream()
                .collect(Collectors.toMap(GroupRef::getId, GroupRef::getName));
        return rows.stream().map(row -> {
            UserProfile profile = profiles.get(row.studentId());
            return row.withNames(profile == null ? null : profile.getFullName(), groupNames.get(row.groupId()));
        }).toList();
    }
}
