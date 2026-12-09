package uz.educentor.learning.quiz.service.impl;

import lombok.RequiredArgsConstructor;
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
import uz.educentor.learning.assignment.entity.AssignmentType;
import uz.educentor.learning.assignment.service.AssignmentService;
import uz.educentor.learning.quiz.dto.QuizRequest;
import uz.educentor.learning.quiz.dto.StudentQuizResponse;
import uz.educentor.learning.quiz.dto.TeacherQuizResponse;
import uz.educentor.learning.quiz.entity.Question;
import uz.educentor.learning.quiz.entity.QuestionOption;
import uz.educentor.learning.quiz.entity.Quiz;
import uz.educentor.learning.quiz.repository.QuizAttemptRepository;
import uz.educentor.learning.quiz.repository.QuizRepository;
import uz.educentor.learning.quiz.service.QuizService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuizServiceImpl implements QuizService {

    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final AssignmentService assignments;
    private final GroupDirectory groups;
    private final CurrentUserProvider currentUser;

    @Override
    @Transactional
    public TeacherQuizResponse create(UUID assignmentId, QuizRequest request) {
        Assignment assignment = assignments.getManaged(assignmentId);
        if (assignment.getType() != AssignmentType.QUIZ) {
            throw new BusinessException("Assignment type is not QUIZ");
        }
        if (quizzes.existsByAssignmentId(assignmentId)) {
            throw new ConflictException("This assignment already has a quiz");
        }
        Quiz quiz = new Quiz();
        quiz.setAssignmentId(assignmentId);
        quiz.setTimeLimitMin(request.timeLimitMin());
        quiz.setMaxAttempts(request.maxAttempts());
        int questionPosition = 0;
        for (QuizRequest.QuestionRequest q : request.questions()) {
            long correct = q.options().stream().filter(QuizRequest.OptionRequest::correct).count();
            if (correct != 1) {
                throw new BusinessException("Question " + (questionPosition + 1) + " must have exactly one correct option");
            }
            Question question = new Question();
            question.setQuiz(quiz);
            question.setText(q.text().trim());
            question.setPosition(questionPosition++);
            int optionPosition = 0;
            for (QuizRequest.OptionRequest o : q.options()) {
                QuestionOption option = new QuestionOption();
                option.setQuestion(question);
                option.setText(o.text().trim());
                option.setCorrect(o.correct());
                option.setPosition(optionPosition++);
                question.getOptions().add(option);
            }
            quiz.getQuestions().add(question);
        }
        return teacherView(quizzes.saveAndFlush(quiz));
    }

    @Override
    @Transactional(readOnly = true)
    public Object view(UUID quizId) {
        Quiz quiz = getRequired(quizId);
        Assignment assignment = assignments.getVisible(quiz.getAssignmentId());
        AuthenticatedUser user = currentUser.current();
        boolean staff = user.hasRole(Role.ADMIN) || user.hasRole(Role.TEACHER)
                && user.id().equals(groups.requireGroup(assignment.getGroupId()).getTeacherId());
        if (staff) {
            return teacherView(quiz);
        }
        int used = attempts.findByQuizIdAndStudentIdOrderByStartedAtAsc(quizId, user.id()).size();
        return new StudentQuizResponse(quiz.getId(), quiz.getAssignmentId(), quiz.getTimeLimitMin(),
                quiz.getMaxAttempts(), used,
                quiz.getQuestions().stream()
                        .map(q -> new StudentQuizResponse.Question(q.getId(), q.getText(), q.getOptions().stream()
                                .map(o -> new StudentQuizResponse.Option(o.getId(), o.getText()))
                                .toList()))
                        .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Object viewByAssignment(UUID assignmentId) {
        Quiz quiz = quizzes.findByAssignmentId(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz of assignment", assignmentId));
        return view(quiz.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Quiz getRequired(UUID quizId) {
        return quizzes.findWithQuestionsById(quizId).orElseThrow(() -> new ResourceNotFoundException("Quiz", quizId));
    }

    private static TeacherQuizResponse teacherView(Quiz quiz) {
        return new TeacherQuizResponse(quiz.getId(), quiz.getAssignmentId(), quiz.getTimeLimitMin(),
                quiz.getMaxAttempts(),
                quiz.getQuestions().stream()
                        .map(q -> new TeacherQuizResponse.Question(q.getId(), q.getText(), q.getOptions().stream()
                                .map(o -> new TeacherQuizResponse.Option(o.getId(), o.getText(), o.isCorrect()))
                                .toList()))
                        .toList());
    }
}
