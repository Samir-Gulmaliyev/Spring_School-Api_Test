package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.RefreshToken;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.RefreshTokenRepository;
import az.iktex.organization.structure.testders.security.IssuedToken;
import az.iktex.organization.structure.testders.security.JwtService;
import az.iktex.organization.structure.testders.security.TokenHashUtil;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private RefreshTokenService service;

    @Test
    void issueNewSessionTokens_shouldCreateTokensAndSaveRefreshToken() {
        Account account = Account.builder().id(1L).enabled(true).build();

        IssuedToken access = new IssuedToken(
                "access-token", "access-jti", Instant.now().plusSeconds(300));

        IssuedToken refresh = new IssuedToken(
                "refresh-token", "refresh-jti", Instant.now().plusSeconds(3600));

        when(jwtService.issueAccessToken(eq(account), anyString())).thenReturn(access);
        when(jwtService.issueRefreshToken(eq(account), anyString())).thenReturn(refresh);

        var result = service.issueNewSessionTokens(account);

        assertEquals("access-token", result.accessToken());
        assertEquals("refresh-token", result.refreshToken());
        assertNotNull(result.sessionId());

        verify(refreshTokenRepository).save(argThat(token ->
                token.getJti().equals("refresh-jti")
                        && token.getSessionId().equals(result.sessionId())
                        && token.getAccount().equals(account)
                        && !token.isRevoked()));
    }

    @Test
    void rotate_shouldRotateSuccessfully() {
        String rawToken = "old-refresh-token";
        String hash = TokenHashUtil.sha256(rawToken);

        Account account = Account.builder().id(1L).enabled(true).build();

        RefreshToken stored = RefreshToken.builder()
                .jti("old-jti")
                .sessionId("session-1")
                .tokenHash(hash)
                .account(account)
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        Claims claims = mockClaims("old-jti", "session-1");

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(stored));

        IssuedToken access = new IssuedToken(
                "new-access", "new-access-jti", Instant.now().plusSeconds(300));

        IssuedToken refresh = new IssuedToken(
                "new-refresh", "new-refresh-jti", Instant.now().plusSeconds(3600));

        when(jwtService.issueAccessToken(eq(account), eq("session-1"))).thenReturn(access);
        when(jwtService.issueRefreshToken(eq(account), eq("session-1"))).thenReturn(refresh);

        RefreshToken nextToken = RefreshToken.builder()
                .jti("new-refresh-jti")
                .sessionId("session-1")
                .tokenHash(TokenHashUtil.sha256("new-refresh"))
                .account(account)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256("new-refresh")))
                .thenReturn(Optional.of(nextToken));

        var result = service.rotate(rawToken);

        assertEquals("new-access", result.accessToken());
        assertEquals("new-refresh", result.refreshToken());
        assertTrue(stored.isRevoked());
        assertEquals("new-refresh-jti", stored.getReplacedByJti());

        verify(refreshTokenRepository).save(stored);
    }

    @Test
    void rotate_shouldThrowWhenStoredTokenNotFound() {
        String rawToken = "invalid-token";
        Claims claims = mockClaims("jti", "session");

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));
    }

    @Test
    void rotate_shouldRevokeSessionWhenJtiMismatch() {
        String rawToken = "token";
        Claims claims = mockClaims("wrong-jti", "session-1");
        RefreshToken stored = validStoredToken(rawToken);

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));

        verify(refreshTokenRepository)
                .revokeAllBySessionId(eq("session-1"), any(Instant.class));
    }

    @Test
    void rotate_shouldRevokeSessionWhenSessionIdMismatch() {
        String rawToken = "token";
        Claims claims = mockClaims("jti-1", "wrong-session");
        RefreshToken stored = validStoredToken(rawToken);

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));

        verify(refreshTokenRepository)
                .revokeAllBySessionId(eq("session-1"), any(Instant.class));
    }

    @Test
    void rotate_shouldDetectRevokedTokenReuse() {
        String rawToken = "token";
        Claims claims = mockClaims("jti-1", "session-1");

        RefreshToken stored = validStoredToken(rawToken);
        stored.setRevoked(true);

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));

        verify(refreshTokenRepository)
                .revokeAllBySessionId(eq("session-1"), any(Instant.class));
    }

    @Test
    void rotate_shouldThrowWhenTokenExpired() {
        String rawToken = "token";
        Claims claims = mockClaims("jti-1", "session-1");

        RefreshToken stored = validStoredToken(rawToken);
        stored.setExpiresAt(Instant.now().minusSeconds(60));

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));

        assertTrue(stored.isRevoked());
    }

    @Test
    void rotate_shouldRevokeAccountTokensWhenAccountDisabled() {
        String rawToken = "token";
        Claims claims = mockClaims("jti-1", "session-1");

        Account account = Account.builder().id(5L).enabled(false).build();

        RefreshToken stored = validStoredToken(rawToken);
        stored.setAccount(account);

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));

        verify(refreshTokenRepository)
                .revokeAllByAccountId(eq(5L), any(Instant.class));
    }

    @Test
    void rotate_shouldThrowWhenNewTokenCannotBeFound() {
        String rawToken = "old-token";
        Claims claims = mockClaims("old-jti", "session-1");

        Account account = Account.builder().id(1L).enabled(true).build();

        RefreshToken stored = validStoredToken(rawToken);
        stored.setJti("old-jti");
        stored.setAccount(account);

        when(jwtService.parseRefreshClaims(rawToken)).thenReturn(claims);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(stored));

        when(jwtService.issueAccessToken(eq(account), eq("session-1")))
                .thenReturn(new IssuedToken(
                        "new-access", "access-jti", Instant.now().plusSeconds(300)));

        when(jwtService.issueRefreshToken(eq(account), eq("session-1")))
                .thenReturn(new IssuedToken(
                        "new-refresh", "new-jti", Instant.now().plusSeconds(3600)));

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256("new-refresh")))
                .thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));
    }

    @Test
    void revokeByRawToken_shouldIgnoreNull() {
        service.revokeByRawToken(null);
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void revokeByRawToken_shouldIgnoreBlank() {
        service.revokeByRawToken("   ");
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void revokeByRawToken_shouldRevokeExistingActiveToken() {
        String rawToken = "token";
        RefreshToken token = validStoredToken(rawToken);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(token));

        service.revokeByRawToken(rawToken);

        assertTrue(token.isRevoked());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void revokeByRawToken_shouldNotSaveAlreadyRevokedToken() {
        String rawToken = "token";
        RefreshToken token = validStoredToken(rawToken);
        token.setRevoked(true);

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.of(token));

        service.revokeByRawToken(rawToken);

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void revokeByRawToken_shouldDoNothingWhenTokenNotFound() {
        String rawToken = "token";

        when(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)))
                .thenReturn(Optional.empty());

        service.revokeByRawToken(rawToken);

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void revokeSession_shouldRevokeWhenSessionIdProvided() {
        service.revokeSession("session-1");

        verify(refreshTokenRepository)
                .revokeAllBySessionId(eq("session-1"), any(Instant.class));
    }

    @Test
    void revokeSession_shouldIgnoreNull() {
        service.revokeSession(null);
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void revokeSession_shouldIgnoreBlank() {
        service.revokeSession(" ");
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void revokeAllForAccount_shouldRevokeWhenIdProvided() {
        service.revokeAllForAccount(1L);

        verify(refreshTokenRepository)
                .revokeAllByAccountId(eq(1L), any(Instant.class));
    }

    @Test
    void revokeAllForAccount_shouldIgnoreNull() {
        service.revokeAllForAccount(null);
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void getActiveSessions_shouldReturnSessions() {
        List<RefreshToken> tokens = List.of(validStoredToken("token"));

        when(refreshTokenRepository.findAllByAccountIdAndRevokedFalseAndExpiresAtAfter(
                eq(1L), any(Instant.class))).thenReturn(tokens);

        assertSame(tokens, service.getActiveSessions(1L));
    }

    private Claims mockClaims(String jti, String sessionId) {
        Claims claims = mock(Claims.class);
        when(claims.getId()).thenReturn(jti);
        when(claims.get("sid", String.class)).thenReturn(sessionId);
        return claims;
    }

    private RefreshToken validStoredToken(String rawToken) {
        return RefreshToken.builder()
                .jti("jti-1")
                .sessionId("session-1")
                .tokenHash(TokenHashUtil.sha256(rawToken))
                .account(Account.builder().id(1L).enabled(true).build())
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();
    }
}