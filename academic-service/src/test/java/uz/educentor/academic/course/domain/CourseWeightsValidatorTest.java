package uz.educentor.academic.course.domain;

import org.junit.jupiter.api.Test;
import uz.educentor.academic.course.entity.GradeComponent;
import uz.educentor.common.exception.BusinessException;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseWeightsValidatorTest {

    @Test
    void validate_sumIsHundred_passes() {
        assertThatCode(() -> CourseWeightsValidator.validate(Map.of(
                GradeComponent.ASSIGNMENT, new BigDecimal("33.33"),
                GradeComponent.EXAM, new BigDecimal("33.34"),
                GradeComponent.QUIZ, new BigDecimal("33.33")))).doesNotThrowAnyException();
    }

    @Test
    void validate_sumNotHundred_fails() {
        assertThatThrownBy(() -> CourseWeightsValidator.validate(Map.of(
                GradeComponent.ASSIGNMENT, BigDecimal.valueOf(50),
                GradeComponent.EXAM, BigDecimal.valueOf(40))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("90");
    }

    @Test
    void validate_zeroWeight_fails() {
        assertThatThrownBy(() -> CourseWeightsValidator.validate(Map.of(
                GradeComponent.ASSIGNMENT, BigDecimal.valueOf(100),
                GradeComponent.EXAM, BigDecimal.ZERO)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void validate_empty_fails() {
        assertThatThrownBy(() -> CourseWeightsValidator.validate(Map.of()))
                .isInstanceOf(BusinessException.class);
    }
}
