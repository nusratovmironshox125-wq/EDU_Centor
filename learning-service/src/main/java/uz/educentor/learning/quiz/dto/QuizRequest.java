package uz.educentor.learning.quiz.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A single-choice quiz: every question has 2–10 options and exactly one of them is correct.
 */
public record QuizRequest(
        @NotNull @Min(1) @Max(300) Integer timeLimitMin,
        @NotNull @Min(1) @Max(20) Integer maxAttempts,
        @NotEmpty @Size(max = 200) List<@Valid QuestionRequest> questions
) {

    public record QuestionRequest(
            @NotBlank @Size(max = 2000) String text,
            @NotNull @Size(min = 2, max = 10) List<@Valid OptionRequest> options
    ) {
    }

    public record OptionRequest(@NotBlank @Size(max = 500) String text, boolean correct) {
    }
}
