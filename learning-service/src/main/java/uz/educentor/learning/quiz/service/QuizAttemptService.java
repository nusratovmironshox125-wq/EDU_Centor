package uz.educentor.learning.quiz.service;

import uz.educentor.learning.quiz.dto.AnswersRequest;
import uz.educentor.learning.quiz.dto.AttemptResponse;
import uz.educentor.learning.quiz.dto.AttemptResultResponse;

import java.util.UUID;

public interface QuizAttemptService {

    /** Starts an attempt, or returns the running one. */
    AttemptResponse start(UUID quizId);

    AttemptResponse saveAnswers(UUID attemptId, AnswersRequest request);

    /** Idempotent: a finished attempt returns its result again. */
    AttemptResultResponse submit(UUID attemptId);

    AttemptResultResponse result(UUID attemptId);

    /** Submits attempts whose time is over; returns how many were submitted. */
    int autoSubmitExpired();
}
