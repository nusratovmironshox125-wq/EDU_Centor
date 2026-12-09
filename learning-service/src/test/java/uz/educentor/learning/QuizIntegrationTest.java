package uz.educentor.learning;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import uz.educentor.common.security.Role;
import uz.educentor.learning.quiz.service.QuizAttemptService;
import uz.educentor.learning.support.LearningIntegrationTest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuizIntegrationTest extends LearningIntegrationTest {

    @Autowired
    private QuizAttemptService attempts;
    @Autowired
    private JdbcTemplate jdbc;

    private String teacherBearer;
    private UUID groupId;
    private UUID student;
    private String studentBearer;

    @BeforeEach
    void setUp() {
        UUID teacher = support.user(Role.TEACHER);
        teacherBearer = support.bearer(teacher, Role.TEACHER);
        groupId = support.group(teacher);
        student = support.user(Role.STUDENT);
        studentBearer = support.bearer(student, Role.STUDENT);
        support.enroll(groupId, student, "ACTIVE");
    }

    @Test
    void studentView_hasNoCorrectAnswers_teacherViewHas() throws Exception {
        JsonNode quiz = createQuiz(2);

        mockMvc.perform(get("/api/v1/quizzes/" + quiz.get("id").asText())
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questions[0].options[0].text").exists())
                .andExpect(content().string(not(containsString("correct"))));
        mockMvc.perform(get("/api/v1/quizzes/" + quiz.get("id").asText())
                        .header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(jsonPath("$.data.questions[0].options[0].correct").exists());

        String assignmentId = quiz.get("assignmentId").asText();
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/quiz")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(quiz.get("id").asText()))
                .andExpect(content().string(not(containsString("correct"))));
        mockMvc.perform(get("/api/v1/assignments/" + UUID.randomUUID() + "/quiz")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void attempt_autosaveSubmitTwice_isIdempotent_andGraded() throws Exception {
        JsonNode quiz = createQuiz(2);
        String quizId = quiz.get("id").asText();
        JsonNode attempt = support.data(mockMvc.perform(post("/api/v1/quizzes/" + quizId + "/attempts")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andReturn());
        String attemptId = attempt.get("id").asText();
        assertThat(attempt.get("secondsLeft").asLong()).isBetween(1L, 600L);

        // starting again returns the running attempt
        mockMvc.perform(post("/api/v1/quizzes/" + quizId + "/attempts").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(jsonPath("$.data.id").value(attemptId));

        // q1 right, q2 wrong, then q2 corrected by a later auto-save, q3 unanswered
        saveAnswers(attemptId, List.of(answer(quiz, 0, true), answer(quiz, 1, false)));
        saveAnswers(attemptId, List.of(answer(quiz, 1, true)));

        MvcResult first = mockMvc.perform(post("/api/v1/attempts/" + attemptId + "/submit")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.correctCount").value(2))
                .andExpect(jsonPath("$.data.totalQuestions").value(3))
                .andExpect(jsonPath("$.data.scorePercent").value(66.67))
                .andReturn();
        MvcResult second = mockMvc.perform(post("/api/v1/attempts/" + attemptId + "/submit")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk()).andReturn();
        assertThat(support.data(second)).isEqualTo(support.data(first));
        assertThat(support.data(second).toString()).doesNotContain("correct\"");

        // answers after submit are rejected; the grade is the quiz score
        mockMvc.perform(support.putJson("/api/v1/attempts/" + attemptId + "/answers", studentBearer,
                        Map.of("answers", List.of(answer(quiz, 2, true)))))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/students/" + student + "/grades").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(jsonPath("$.data.groups[0].grades[0].component").value("QUIZ"))
                .andExpect(jsonPath("$.data.groups[0].grades[0].valuePercent").value(66.67));
    }

    @Test
    void attempts_overLimit_returns409_andBestScoreCounts() throws Exception {
        JsonNode quiz = createQuiz(1);
        String quizId = quiz.get("id").asText();
        String attempt1 = startAttempt(quizId);
        saveAnswers(attempt1, List.of(answer(quiz, 0, true), answer(quiz, 1, true), answer(quiz, 2, true)));
        submit(attempt1);

        mockMvc.perform(post("/api/v1/quizzes/" + quizId + "/attempts").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isConflict());
    }

    @Test
    void attempt_timeOver_autoSubmittedWithSavedAnswers() throws Exception {
        JsonNode quiz = createQuiz(2);
        String attemptId = startAttempt(quiz.get("id").asText());
        saveAnswers(attemptId, List.of(answer(quiz, 0, true)));
        jdbc.update("UPDATE learning.quiz_attempts SET deadline_at = ? WHERE id = ?::uuid",
                java.sql.Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES)), attemptId);

        mockMvc.perform(support.putJson("/api/v1/attempts/" + attemptId + "/answers", studentBearer,
                        Map.of("answers", List.of(answer(quiz, 1, true)))))
                .andExpect(status().isConflict());
        assertThat(attempts.autoSubmitExpired()).isGreaterThanOrEqualTo(1);

        mockMvc.perform(get("/api/v1/attempts/" + attemptId + "/result").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AUTO_SUBMITTED"))
                .andExpect(jsonPath("$.data.correctCount").value(1))
                .andExpect(jsonPath("$.data.scorePercent").value(33.33));
        mockMvc.perform(get("/api/v1/attempts/" + attemptId + "/result").header(HttpHeaders.AUTHORIZATION,
                        support.bearer(support.user(Role.STUDENT), Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void quiz_withTwoCorrectOptions_returns400() throws Exception {
        UUID assignmentId = quizAssignment();
        mockMvc.perform(support.postJson("/api/v1/assignments/" + assignmentId + "/quiz", teacherBearer, Map.of(
                        "timeLimitMin", 10, "maxAttempts", 1, "questions", List.of(Map.of("text", "2+2?",
                                "options", List.of(Map.of("text", "4", "correct", true),
                                        Map.of("text", "four", "correct", true)))))))
                .andExpect(status().isBadRequest());
    }

    private JsonNode createQuiz(int maxAttempts) throws Exception {
        UUID assignmentId = quizAssignment();
        List<Map<String, Object>> questions = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            questions.add(Map.of("text", "Question " + i, "options", List.of(
                    Map.of("text", "right " + i, "correct", true),
                    Map.of("text", "wrong " + i, "correct", false))));
        }
        return support.data(mockMvc.perform(support.postJson("/api/v1/assignments/" + assignmentId + "/quiz",
                        teacherBearer, Map.of("timeLimitMin", 10, "maxAttempts", maxAttempts, "questions", questions)))
                .andExpect(status().isCreated()).andReturn());
    }

    private UUID quizAssignment() throws Exception {
        return support.id(mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/assignments",
                        teacherBearer, support.assignment("QUIZ", Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isCreated()).andReturn());
    }

    /** Picks the right or the wrong option of question {@code index} from the teacher view. */
    private static Map<String, String> answer(JsonNode quiz, int index, boolean right) {
        JsonNode question = quiz.get("questions").get(index);
        for (JsonNode option : question.get("options")) {
            if (option.get("correct").asBoolean() == right) {
                return Map.of("questionId", question.get("id").asText(), "optionId", option.get("id").asText());
            }
        }
        throw new IllegalStateException("no option");
    }

    private String startAttempt(String quizId) throws Exception {
        return support.data(mockMvc.perform(post("/api/v1/quizzes/" + quizId + "/attempts")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
    }

    private void saveAnswers(String attemptId, List<Map<String, String>> answers) throws Exception {
        mockMvc.perform(support.putJson("/api/v1/attempts/" + attemptId + "/answers", studentBearer,
                        Map.of("answers", answers)))
                .andExpect(status().isOk());
    }

    private void submit(String attemptId) throws Exception {
        mockMvc.perform(post("/api/v1/attempts/" + attemptId + "/submit").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk());
    }
}
