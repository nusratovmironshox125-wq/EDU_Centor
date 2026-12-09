package uz.educentor.insight.attendance.service;

import uz.educentor.insight.attendance.dto.AttendanceFact;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.domain.AttendanceMark;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceInsightService {

    /** Stores the mark and recomputes the student's attendance in the group. */
    void apply(AttendanceFact fact, Instant at);

    Optional<AttendanceStatsRow> stats(UUID studentId, UUID groupId);

    /** Keyed by student id, then group id. */
    Map<UUID, Map<UUID, AttendanceStatsRow>> statsOfGroups(Collection<UUID> groupIds);

    List<AttendanceMark> marks(UUID studentId, UUID groupId);

    /** Totals between the dates with the BR-07 percent. */
    List<AttendanceStatsRow> totalsBetween(Collection<UUID> groupIds, LocalDate from, LocalDate to);

    BigDecimal percent(int present, int late, int total);
}
