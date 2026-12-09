package uz.educentor.insight.grade.service;

import uz.educentor.insight.grade.dto.GradeFact;
import uz.educentor.insight.grade.dto.GradeStatsRow;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface GradeInsightService {

    /** Stores the grade and recomputes average, last values and trend of the student in the group. */
    void apply(GradeFact fact, Instant at);

    Optional<GradeStatsRow> stats(UUID studentId, UUID groupId);

    /** Keyed by student id, then group id. */
    Map<UUID, Map<UUID, GradeStatsRow>> statsOfGroups(Collection<UUID> groupIds);

    List<BigDecimal> valuesOldestFirst(UUID studentId, UUID groupId);

    /** Assignments of the group the student already has a grade for. */
    Set<UUID> gradedAssignments(UUID studentId, UUID groupId);
}
