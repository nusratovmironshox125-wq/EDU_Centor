package uz.educentor.auth.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param login phone (+998...) or email
 */
public record LoginRequest(
        @NotBlank @Size(max = 150) String login,
        @NotBlank @Size(max = 72) String password
) {
}
