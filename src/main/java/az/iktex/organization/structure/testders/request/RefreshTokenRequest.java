package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.validation.ValidationMessage;
import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        String refreshToken
) {
    @Override
    public String toString() {
        return "RefreshTokenRequest[refreshToken=***]";
    }
}