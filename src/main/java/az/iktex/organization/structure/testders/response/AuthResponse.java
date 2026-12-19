package az.iktex.organization.structure.testders.response;

import java.time.Instant;

public record AuthResponse(
        String accessToken,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt,
        String tokenType,
        String sessionId,
        String username,
        String role
) {
}