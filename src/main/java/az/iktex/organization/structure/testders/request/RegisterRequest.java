package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.validation.StrongPassword;
import az.iktex.organization.structure.testders.validation.ValidationMessage;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(min = 3, max = 50, message = ValidationMessage.Keys.SIZE)
        @Pattern(regexp = "^[a-zA-Z0-9._]+$", message = ValidationMessage.Keys.USERNAME_PATTERN)
        String username,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Email(message = ValidationMessage.Keys.EMAIL)
        String email,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @StrongPassword(message = ValidationMessage.Keys.PASSWORD_STRONG)
        String password
) {
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", email=" + email + ", password=***]";
    }
}