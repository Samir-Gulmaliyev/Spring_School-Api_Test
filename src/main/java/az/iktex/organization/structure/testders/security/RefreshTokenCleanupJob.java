package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob {

    private final RefreshTokenRepository refreshTokenRepository;

    @Scheduled(cron = "${app.security.token-cleanup-cron:0 0 * * * *}")
    @Transactional
    public void cleanupExpiredOrRevokedTokens() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(1));
        int deleted = refreshTokenRepository.deleteExpiredOrOldRevoked(cutoff);
        if (deleted > 0) {
            log.info("Cleaned up {} expired or revoked refresh tokens", deleted);
        }
    }
}