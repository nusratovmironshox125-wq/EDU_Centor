package uz.educentor.auth.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import uz.educentor.common.security.Role;

public record UserCreateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Pattern(regexp = UserConstraints.PHONE_REGEX, message = UserConstraints.PHONE_MESSAGE) String phone,
        @Email @Size(max = 150) String email,
        @NotBlank @Size(min = UserConstraints.PASSWORD_MIN, max = UserConstraints.PASSWORD_MAX) String password,
        @NotNull Role role
) {
}
