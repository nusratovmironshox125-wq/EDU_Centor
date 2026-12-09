package uz.educentor.learning.grade.service;

import uz.educentor.learning.grade.dto.GradeCommand;
import uz.educentor.learning.grade.dto.GradeHistoryResponse;
import uz.educentor.learning.grade.dto.GradeResponse;
import uz.educentor.learning.grade.dto.ManualGradeRequest;
import uz.educentor.learning.grade.entity.GradeSourceType;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface GradeService {

    /**
     * Creates or changes the grade of one source (upsert), writes the change log and publishes
     * {@code grade.assigned} when the value changed. Joins the caller's transaction.
     */
    GradeResponse record(GradeCommand command);

    GradeResponse recordManual(UUID groupId, ManualGradeRequest request);

    List<GradeHistoryResponse> history(UUID gradeId);

    /** studentId → grade for one source; used to show which submissions are graded. */
    Map<UUID, GradeResponse> gradesOfSource(GradeSourceType sourceType, UUID sourceId, Collection<UUID> studentIds);
}
