package uz.educentor.learning.quiz.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;

/**
 * Scores a quiz attempt: percent of questions answered with the correct option. Pure domain code.
 */
public final class QuizScorer {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 2;

    /**
     * @param correctOptionByQuestion the correct option of every question in the quiz
     * @param chosenOptionByQuestion  the student's answers; missing questions count as wrong
     */
    public Score score(Map<UUID, UUID> correctOptionByQuestion, Map<UUID, UUID> chosenOptionByQuestion) {
        int total = correctOptionByQuestion.size();
        int correct = (int) correctOptionByQuestion.entrySet().stream()
                .filter(e -> e.getValue().equals(chosenOptionByQuestion.get(e.getKey())))
                .count();
        BigDecimal percent = total == 0
                ? BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(correct).multiply(HUNDRED).divide(BigDecimal.valueOf(total), SCALE,
                RoundingMode.HALF_UP);
        return new Score(correct, total, percent);
    }

    public record Score(int correct, int total, BigDecimal percent) {
    }
}
