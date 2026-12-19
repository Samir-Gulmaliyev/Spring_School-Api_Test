package az.iktex.organization.structure.testders.repository;

import az.iktex.organization.structure.testders.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByJti(String jti);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByAccountIdAndRevokedFalseAndExpiresAtAfter(Long accountId, Instant now);

    @Modifying
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revoked = true, rt.revokedAt = :now
            WHERE rt.sessionId = :sessionId AND rt.revoked = false
            """)
    int revokeAllBySessionId(@Param("sessionId") String sessionId, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revoked = true, rt.revokedAt = :now
            WHERE rt.account.id = :accountId AND rt.revoked = false
            """)
    int revokeAllByAccountId(@Param("accountId") Long accountId, @Param("now") Instant now);

    @Modifying
    @Query("""
            DELETE FROM RefreshToken rt
            WHERE rt.expiresAt < :cutoff OR (rt.revoked = true AND rt.revokedAt < :cutoff)
            """)
    int deleteExpiredOrOldRevoked(@Param("cutoff") Instant cutoff);
}