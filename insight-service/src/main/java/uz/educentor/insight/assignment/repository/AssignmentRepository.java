package uz.educentor.insight.assignment.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.assignment.dto.AssignmentFact;
import uz.educentor.insight.assignment.dto.SubmissionFact;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AssignmentRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public void upsertAssignment(AssignmentFact fact) {
        jdbc.update("""
                INSERT INTO assignment_refs (assignment_id, group_id, title, type, deadline)
                VALUES (:id, :group, :title, :type, :deadline)
                ON CONFLICT (assignment_id) DO UPDATE
                    SET title = EXCLUDED.title, type = EXCLUDED.type, deadline = EXCLUDED.deadline""",
                new MapSqlParameterSource().addValue("id", fact.assignmentId()).addValue("group", fact.groupId())
                        .addValue("title", fact.title()).addValue("type", fact.type())
                        .addValue("deadline", Timestamp.from(fact.deadline())));
    }

    public void addSubmission(SubmissionFact fact) {
        jdbc.update("""
                INSERT INTO submission_records (assignment_id, student_id, first_submitted)
                VALUES (:assignment, :student, :at)
                ON CONFLICT (assignment_id, student_id) DO UPDATE
                    SET first_submitted = LEAST(submission_records.first_submitted, EXCLUDED.first_submitted)""",
                new MapSqlParameterSource().addValue("assignment", fact.assignmentId())
                        .addValue("student", fact.studentId()).addValue("at", Timestamp.from(fact.submittedAt())));
    }

    /** Non-quiz assignments of the group whose deadline is between the times and that the student never sent. */
    public List<UUID> overdueWithoutSubmission(UUID studentId, UUID groupId, Instant from, Instant now) {
        return jdbc.queryForList("""
                        SELECT a.assignment_id FROM assignment_refs a
                        WHERE a.group_id = :group AND a.type <> 'QUIZ'
                          AND a.deadline > :from AND a.deadline < :now
                          AND NOT EXISTS (SELECT 1 FROM submission_records s
                                          WHERE s.assignment_id = a.assignment_id AND s.student_id = :student)""",
                new MapSqlParameterSource().addValue("group", groupId).addValue("student", studentId)
                        .addValue("from", Timestamp.from(from)).addValue("now", Timestamp.from(now)),
                UUID.class);
    }
}
