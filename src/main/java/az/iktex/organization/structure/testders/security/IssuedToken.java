package az.iktex.organization.structure.testders.security;

import java.time.Instant;

public record IssuedToken(
        String token,
        String jti,
        Instant expiresAt
) {
}