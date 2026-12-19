package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.RefreshToken;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.RefreshTokenRepository;
import az.iktex.organization.structure.testders.security.IssuedToken;
import az.iktex.organization.structure.testders.security.JwtService;
import az.iktex.organization.structure.testders.security.TokenHashUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    public record TokenPair(
            String accessToken,
            Instant accessTokenExpiresAt,
            String refreshToken,
            Instant refreshTokenExpiresAt,
            String sessionId
    ) {
    }

    @Transactional
    public TokenPair issueNewSessionTokens(Account account) {
        String sessionId = UUID.randomUUID().toString();
        return issueTokensForSession(account, sessionId);
    }

    @Transactional
    public TokenPair rotate(String rawRefreshToken) {
        Claims claims = jwtService.parseRefreshClaims(rawRefreshToken);
        String jti = claims.getId();
        String sessionId = claims.get("sid", String.class);
        String tokenHash = TokenHashUtil.sha256(rawRefreshToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));

        if (!jti.equals(stored.getJti()) || !sessionId.equals(stored.getSessionId())) {
            refreshTokenRepository.revokeAllBySessionId(stored.getSessionId(), Instant.now());
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        if (stored.isRevoked()) {
            // Reuse detection: ləğv olunmuş token təkrar göndərilib -> bütün sessiyanı bağla
            refreshTokenRepository.revokeAllBySessionId(stored.getSessionId(), Instant.now());
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
        }

        if (stored.isExpired()) {
            stored.revoke(null);
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED);
        }

        Account account = stored.getAccount();
        if (!account.isEnabled()) {
            refreshTokenRepository.revokeAllByAccountId(account.getId(), Instant.now());
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
        }

        TokenPair nextPair = issueTokensForSession(account, stored.getSessionId());
        RefreshToken nextEntity = refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(nextPair.refreshToken()))
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));

        stored.revoke(nextEntity.getJti());
        refreshTokenRepository.save(stored);
        return nextPair;
    }

    @Transactional
    public void revokeByRawToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = TokenHashUtil.sha256(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(token -> {
                    if (!token.isRevoked()) {
                        token.revoke(null);
                        refreshTokenRepository.save(token);
                    }
                });
    }

    @Transactional
    public void revokeSession(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            refreshTokenRepository.revokeAllBySessionId(sessionId, Instant.now());
        }
    }

    @Transactional
    public void revokeAllForAccount(Long accountId) {
        if (accountId != null) {
            refreshTokenRepository.revokeAllByAccountId(accountId, Instant.now());
        }
    }

    @Transactional(readOnly = true)
    public List<RefreshToken> getActiveSessions(Long accountId) {
        return refreshTokenRepository.findAllByAccountIdAndRevokedFalseAndExpiresAtAfter(accountId, Instant.now());
    }

    private TokenPair issueTokensForSession(Account account, String sessionId) {
        IssuedToken access = jwtService.issueAccessToken(account, sessionId);
        IssuedToken refresh = jwtService.issueRefreshToken(account, sessionId);

        RefreshToken entity = RefreshToken.builder()
                .jti(refresh.jti())
                .sessionId(sessionId)
                .tokenHash(TokenHashUtil.sha256(refresh.token()))
                .account(account)
                .expiresAt(refresh.expiresAt())
                .revoked(false)
                .build();

        refreshTokenRepository.save(entity);

        return new TokenPair(
                access.token(),
                access.expiresAt(),
                refresh.token(),
                refresh.expiresAt(),
                sessionId
        );
    }
}