package uz.educentor.learning.quiz.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;
import uz.educentor.learning.assignment.entity.Assignment;
import uz.educentor.learning.assignment.service.AssignmentService;
import uz.educentor.learning.grade.dto.GradeCommand;
import uz.educentor.learning.grade.entity.GradeSourceType;
import uz.educentor.learning.grade.service.GradeService;
import uz.educentor.learning.quiz.domain.QuizScorer;
import uz.educentor.learning.quiz.dto.AnswersRequest;
import uz.educentor.learning.quiz.dto.AttemptResponse;
import uz.educentor.learning.quiz.dto.AttemptResultResponse;
import uz.educentor.learning.quiz.entity.AttemptAnswer;
import uz.educentor.learning.quiz.entity.AttemptStatus;
import uz.educentor.learning.quiz.entity.Question;
import uz.educentor.learning.quiz.entity.QuestionOption;
import uz.educentor.learning.quiz.entity.Quiz;
import uz.educentor.learning.quiz.entity.QuizAttempt;
import uz.educentor.learning.quiz.repository.AttemptAnswerRepository;
import uz.educentor.learning.quiz.repository.QuizAttemptRepository;
import uz.educentor.learning.quiz.service.QuizAttemptService;
import uz.educentor.learning.quiz.service.QuizService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuizAttemptServiceImpl implements QuizAttemptService {

    private static final int AUTO_SUBMIT_BATCH = 100;

    private final QuizAttemptRepository attempts;
    private final AttemptAnswerRepository answers;
    private final QuizService quizzes;
    private final AssignmentService assignments;
    private final GradeService grades;
    private final GroupDirectory groups;
    private final CurrentUserProvider currentUser;
    private final Clock clock;
    private final QuizScorer scorer = new QuizScorer();

    @Override
    @Transactional
    public AttemptResponse start(UUID quizId) {
        AuthenticatedUser student = currentUser.current();
        Quiz quiz = quizzes.getRequired(quizId);
        Assignment assignment = assignments.getVisible(quiz.getAssignmentId());
        if (!student.hasRole(Role.STUDENT) || !groups.isActiveStudent(assignment.getGroupId(), student.id())) {
            throw new AccessDeniedException("Only active students of the group can take the quiz");
        }
        Instant now = now();
        var running = attempts.findByQuizIdAndStudentIdAndStatus(quizId, student.id(), AttemptStatus.IN_PROGRESS);
        if (running.isPresent()) {
            if (!running.get().isExpired(now)) {
                return toResponse(running.get(), now);
            }
            finish(attempts.findForUpdate(running.get().getId()).orElseThrow(), quiz, assignment,
                    AttemptStatus.AUTO_SUBMITTED, now);
        }
        int used = attempts.findByQuizIdAndStudentIdOrderByStartedAtAsc(quizId, student.id()).size();
        if (used >= quiz.getMaxAttempts()) {
            throw new ConflictException("No attempts left (" + quiz.getMaxAttempts() + " allowed)");
        }
        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuizId(quizId);
        attempt.setStudentId(student.id());
        attempt.setStartedAt(now);
        attempt.setDeadlineAt(now.plus(Duration.ofMinutes(quiz.getTimeLimitMin())));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        return toResponse(attempts.saveAndFlush(attempt), now);
    }

    @Override
    @Transactional
    public AttemptResponse saveAnswers(UUID attemptId, AnswersRequest request) {
        QuizAttempt attempt = ownAttemptForUpdate(attemptId);
        Instant now = now();
        if (attempt.getStatus().isFinished()) {
            throw new ConflictException("Attempt is already submitted");
        }
        if (attempt.isExpired(now)) {
            throw new ConflictException("Time is over");
        }
        Quiz quiz = quizzes.getRequired(attempt.getQuizId());
        Map<UUID, Question> questions = quiz.getQuestions().stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        Map<UUID, AttemptAnswer> existing = answers.findByAttemptId(attemptId).stream()
                .collect(Collectors.toMap(AttemptAnswer::getQuestionId, Function.identity()));
        for (AnswersRequest.Answer answer : request.answers()) {
            Question question = questions.get(answer.questionId());
            if (question == null || question.getOptions().stream()
                    .noneMatch(o -> o.getId().equals(answer.optionId()))) {
                throw new BusinessException("Option " + answer.optionId() + " does not belong to question "
                        + answer.questionId());
            }
            AttemptAnswer row = existing.computeIfAbsent(answer.questionId(), id -> {
                AttemptAnswer created = new AttemptAnswer();
                created.setAttemptId(attemptId);
                created.setQuestionId(id);
                return created;
            });
            row.setOptionId(answer.optionId());
            answers.save(row);
        }
        answers.flush();
        return toResponse(attempt, now);
    }

    @Override
    @Transactional
    public AttemptResultResponse submit(UUID attemptId) {
        QuizAttempt attempt = ownAttemptForUpdate(attemptId);
        Quiz quiz = quizzes.getRequired(attempt.getQuizId());
        if (!attempt.getStatus().isFinished()) {
            Assignment assignment = assignments.getVisible(quiz.getAssignmentId());
            Instant now = now();
            AttemptStatus status = attempt.isExpired(now) ? AttemptStatus.AUTO_SUBMITTED : AttemptStatus.SUBMITTED;
            finish(attempt, quiz, assignment, status, now);
        }
        return toResult(attempt, quiz);
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptResultResponse result(UUID attemptId) {
        QuizAttempt attempt = attempts.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt", attemptId));
        Quiz quiz = quizzes.getRequired(attempt.getQuizId());
        AuthenticatedUser user = currentUser.current();
        if (!user.id().equals(attempt.getStudentId())) {
            assignments.getManaged(quiz.getAssignmentId());
        }
        if (!attempt.getStatus().isFinished()) {
            throw new ConflictException("Attempt is not submitted yet");
        }
        return toResult(attempt, quiz);
    }

    @Override
    @Transactional
    public int autoSubmitExpired() {
        Instant now = now();
        List<UUID> expired = attempts.lockExpired(now, AUTO_SUBMIT_BATCH);
        for (UUID id : expired) {
            QuizAttempt attempt = attempts.findById(id).orElseThrow();
            Quiz quiz = quizzes.getRequired(attempt.getQuizId());
            finish(attempt, quiz, assignments.getRequired(quiz.getAssignmentId()),
                    AttemptStatus.AUTO_SUBMITTED, now);
        }
        return expired.size();
    }

    private void finish(QuizAttempt attempt, Quiz quiz, Assignment assignment, AttemptStatus status, Instant now) {
        var score = scorer.score(correctOptions(quiz), chosenOptions(attempt.getId()));
        attempt.setScore(score.percent());
        attempt.setStatus(status);
        attempt.setFinishedAt(now.isAfter(attempt.getDeadlineAt()) ? attempt.getDeadlineAt() : now);
        attempts.saveAndFlush(attempt);
        BigDecimal best = attempts.findByQuizIdAndStudentIdOrderByStartedAtAsc(quiz.getId(), attempt.getStudentId())
                .stream()
                .map(QuizAttempt::getScore)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(score.percent());
        grades.record(new GradeCommand(attempt.getStudentId(), assignment.getGroupId(), assignment.getComponent(),
                GradeSourceType.QUIZ, assignment.getId(), assignment.getTitle(), best, null));
    }

    /** Database precision (microseconds), so a stored attempt reads back exactly as it was returned. */
    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private QuizAttempt ownAttemptForUpdate(UUID attemptId) {
        QuizAttempt attempt = attempts.findForUpdate(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt", attemptId));
        if (!attempt.getStudentId().equals(currentUser.current().id())) {
            throw new AccessDeniedException("Not your attempt");
        }
        return attempt;
    }

    private static Map<UUID, UUID> correctOptions(Quiz quiz) {
        Map<UUID, UUID> correct = new HashMap<>();
        for (Question question : quiz.getQuestions()) {
            question.getOptions().stream().filter(QuestionOption::isCorrect).findFirst()
                    .ifPresent(option -> correct.put(question.getId(), option.getId()));
        }
        return correct;
    }

    private Map<UUID, UUID> chosenOptions(UUID attemptId) {
        return answers.findByAttemptId(attemptId).stream()
                .collect(Collectors.toMap(AttemptAnswer::getQuestionId, AttemptAnswer::getOptionId));
    }

    private AttemptResponse toResponse(QuizAttempt attempt, Instant now) {
        long left = attempt.getStatus().isFinished() || attempt.isExpired(now)
                ? 0
                : Duration.between(now, attempt.getDeadlineAt()).toSeconds();
        return new AttemptResponse(attempt.getId(), attempt.getQuizId(), attempt.getStatus(), attempt.getStartedAt(),
                attempt.getDeadlineAt(), left, chosenOptions(attempt.getId()));
    }

    private AttemptResultResponse toResult(QuizAttempt attempt, Quiz quiz) {
        var score = scorer.score(correctOptions(quiz), chosenOptions(attempt.getId()));
        return new AttemptResultResponse(attempt.getId(), quiz.getId(), attempt.getStudentId(), attempt.getStatus(),
                attempt.getStartedAt(), attempt.getFinishedAt(), score.correct(), score.total(),
                attempt.getScore());
    }
}
