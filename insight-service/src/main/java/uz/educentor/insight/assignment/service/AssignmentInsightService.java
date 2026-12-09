package uz.educentor.insight.assignment.service;

import uz.educentor.insight.assignment.dto.AssignmentFact;
import uz.educentor.insight.assignment.dto.SubmissionFact;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public interface AssignmentInsightService {

    void applyAssignment(AssignmentFact fact);

    void applySubmission(SubmissionFact fact);

    /**
     * Assignments (not quizzes) with a deadline after {@code since} and before {@code now} that the student
     * neither submitted nor got a grade for.
     */
    int overdueUnsubmitted(UUID studentId, UUID groupId, Instant since, Instant now, Set<UUID> graded);
}
