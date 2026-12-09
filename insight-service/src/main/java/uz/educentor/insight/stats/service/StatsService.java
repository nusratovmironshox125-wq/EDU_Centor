package uz.educentor.insight.stats.service;

import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.insight.stats.dto.AttendanceReport;
import uz.educentor.insight.stats.dto.GroupStats;
import uz.educentor.insight.stats.dto.StudentStats;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StatsService {

    /** ADMIN or the group's teacher. Teachers see payment badges without amounts. */
    GroupStats groupStats(UUID groupId);

    /** Anyone who may view the student (BR-14). Teachers see only their groups, without amounts. */
    StudentStats studentStats(UUID studentId);

    /** ADMIN (any or every group) or TEACHER (own group, required). Dates default to the current month. */
    AttendanceReport attendanceReport(UUID groupId, LocalDate from, LocalDate to);

    /** Without access checks, for dashboards. */
    List<GroupStats> buildGroups(Collection<GroupRef> groups, boolean showAmounts);

    /** Without access checks, for dashboards. {@code groupIds} null means every group of the student. */
    StudentStats buildStudent(UUID studentId, Collection<UUID> groupIds, boolean showAmounts, boolean showRisk);
}
