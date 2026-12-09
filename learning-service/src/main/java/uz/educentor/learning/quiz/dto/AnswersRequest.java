package uz.educentor.learning.quiz.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Auto-save: the given answers replace earlier answers to the same questions.
 */
public record AnswersRequest(@NotNull @Size(max = 200) List<@Valid Answer> answers) {

    public record Answer(@NotNull UUID questionId, @NotNull UUID optionId) {
    }
}
