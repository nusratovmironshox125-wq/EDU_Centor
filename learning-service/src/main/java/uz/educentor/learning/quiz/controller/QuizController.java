package uz.educentor.learning.quiz.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.learning.quiz.dto.AnswersRequest;
import uz.educentor.learning.quiz.dto.AttemptResponse;
import uz.educentor.learning.quiz.dto.AttemptResultResponse;
import uz.educentor.learning.quiz.dto.QuizRequest;
import uz.educentor.learning.quiz.dto.TeacherQuizResponse;
import uz.educentor.learning.quiz.service.QuizAttemptService;
import uz.educentor.learning.quiz.service.QuizService;

import java.util.UUID;

@Tag(name = "Quizzes")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizzes;
    private final QuizAttemptService attempts;
    private final ResponseFactory responses;

    @Operation(summary = "Create the quiz of a QUIZ assignment (single choice, one correct option per question)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Not a QUIZ assignment or wrong options"),
            @ApiResponse(responseCode = "409", description = "Quiz already exists")})
    @PreAuthorize("hasRole('TEACHER')")
    @PostMapping("/assignments/{assignmentId}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<TeacherQuizResponse> create(
            @PathVariable UUID assignmentId, @Valid @RequestBody QuizRequest request) {
        return responses.ok(quizzes.create(assignmentId, request));
    }

    @Operation(summary = "Get a quiz. Students never get the correct answers")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    @GetMapping("/quizzes/{quizId}")
    public uz.educentor.common.api.ApiResponse<Object> get(@PathVariable UUID quizId) {
        return responses.ok(quizzes.view(quizId));
    }

    @Operation(summary = "Get the quiz of a QUIZ assignment. Students never get the correct answers")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group"),
            @ApiResponse(responseCode = "404", description = "No quiz for this assignment yet")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    @GetMapping("/assignments/{assignmentId}/quiz")
    public uz.educentor.common.api.ApiResponse<Object> getByAssignment(@PathVariable UUID assignmentId) {
        return responses.ok(quizzes.viewByAssignment(assignmentId));
    }

    @Operation(summary = "Start an attempt (or get the running one); the timer runs on the server")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Started"),
            @ApiResponse(responseCode = "409", description = "No attempts left")})
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/quizzes/{quizId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<AttemptResponse> start(@PathVariable UUID quizId) {
        return responses.ok(attempts.start(quizId));
    }

    @Operation(summary = "Auto-save answers of a running attempt")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Saved"),
            @ApiResponse(responseCode = "409", description = "Time is over or already submitted")})
    @PreAuthorize("hasRole('STUDENT')")
    @PutMapping("/attempts/{attemptId}/answers")
    public uz.educentor.common.api.ApiResponse<AttemptResponse> saveAnswers(
            @PathVariable UUID attemptId, @Valid @RequestBody AnswersRequest request) {
        return responses.ok(attempts.saveAnswers(attemptId, request));
    }

    @Operation(summary = "Submit an attempt (idempotent)")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Result"))
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/attempts/{attemptId}/submit")
    public uz.educentor.common.api.ApiResponse<AttemptResultResponse> submit(@PathVariable UUID attemptId) {
        return responses.ok(attempts.submit(attemptId));
    }

    @Operation(summary = "Result of a submitted attempt (score only, no correct answers)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "409", description = "Not submitted yet")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    @GetMapping("/attempts/{attemptId}/result")
    public uz.educentor.common.api.ApiResponse<AttemptResultResponse> result(@PathVariable UUID attemptId) {
        return responses.ok(attempts.result(attemptId));
    }
}
