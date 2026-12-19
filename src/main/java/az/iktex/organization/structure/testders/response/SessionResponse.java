package az.iktex.organization.structure.testders.response;

import java.time.Instant;

public record SessionResponse(
        String sessionId,
        Instant createdAt,
        Instant expiresAt,
        boolean currentSession
) {
}