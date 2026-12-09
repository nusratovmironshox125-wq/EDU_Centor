package uz.educentor.academic.gradingscheme.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.academic.gradingscheme.entity.GradingSchemeCode;

public record GradingSchemeRequest(
        @NotNull GradingSchemeCode code,
        @NotBlank @Size(max = 100) String name,
        JsonNode config
) {
}
