package uz.educentor.learning.quiz.domain;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class QuizScorerTest {

    private final QuizScorer scorer = new QuizScorer();
    private final UUID q1 = UUID.randomUUID();
    private final UUID q2 = UUID.randomUUID();
    private final UUID q3 = UUID.randomUUID();
    private final UUID right1 = UUID.randomUUID();
    private final UUID right2 = UUID.randomUUID();
    private final UUID right3 = UUID.randomUUID();

    @Test
    void score_partlyCorrectAndUnanswered() {
        var score = scorer.score(Map.of(q1, right1, q2, right2, q3, right3),
                Map.of(q1, right1, q2, UUID.randomUUID()));

        assertThat(score.correct()).isEqualTo(1);
        assertThat(score.total()).isEqualTo(3);
        assertThat(score.percent()).isEqualByComparingTo("33.33");
    }

    @Test
    void score_allCorrect_isHundred() {
        assertThat(scorer.score(Map.of(q1, right1), Map.of(q1, right1)).percent()).isEqualByComparingTo("100.00");
    }

    @Test
    void score_emptyQuiz_isZero() {
        assertThat(scorer.score(Map.of(), Map.of()).percent()).isEqualByComparingTo("0.00");
    }
}
