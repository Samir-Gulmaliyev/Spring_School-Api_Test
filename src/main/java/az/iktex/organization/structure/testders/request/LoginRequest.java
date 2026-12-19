package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.validation.ValidationMessage;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        String usernameOrEmail,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        String password
) {
    @Override
    public String toString() {
        return "LoginRequest[usernameOrEmail=" + usernameOrEmail + ", password=***]";
    }
}