
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.RefreshToken;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_success() {
        RegisterRequest request =
                new RegisterRequest(" user ", " TEST@MAIL.COM ", "Password123");

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("Password123")).thenReturn("encoded");
        when(refreshTokenService.issueNewSessionTokens(any()))
                .thenReturn(new RefreshTokenService.TokenPair(
                        "access", Instant.now(), "refresh", Instant.now(), "session"));

        var result = authService.register(request);

        assertEquals("user", result.username());
        assertEquals("USER", result.role());
        assertEquals("Bearer", result.tokenType());
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void register_usernameExists() {
        when(accountRepository.existsByUsername("user")).thenReturn(true);

        assertThrows(UnauthorizedException.class, () ->
                authService.register(
                        new RegisterRequest("user", "test@mail.com", "Password123")));

        verify(accountRepository, never()).save(any());
    }

    @Test
    void register_emailExists() {
        when(accountRepository.existsByEmail("test@mail.com")).thenReturn(true);

        assertThrows(UnauthorizedException.class, () ->
                authService.register(
                        new RegisterRequest("user", "TEST@MAIL.COM", "Password123")));

        verify(accountRepository, never()).save(any());
    }

    @Test
    void login_success() {
        Account account = Account.builder()
                .id(1L).username("user").email("test@mail.com")
                .password("encoded").role(Role.USER).enabled(true).build();

        when(accountRepository.findByUsername("user")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("Password123", "encoded")).thenReturn(true);
        when(refreshTokenService.issueNewSessionTokens(account))
                .thenReturn(new RefreshTokenService.TokenPair(
                        "access", Instant.now(), "refresh", Instant.now(), "session"));

        var result = authService.login(new LoginRequest(" user ", "Password123"));

        assertEquals("user", result.username());
        assertEquals("USER", result.role());
    }

    @Test
    void login_accountNotFound() {
        when(accountRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        when(accountRepository.findByEmail("unknown")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () ->
                authService.login(new LoginRequest("unknown", "Password123")));
    }

    @Test
    void login_accountDisabled() {
        Account account = Account.builder().enabled(false).build();
        when(accountRepository.findByUsername("user")).thenReturn(Optional.of(account));

        assertThrows(UnauthorizedException.class, () ->
                authService.login(new LoginRequest("user", "Password123")));
    }

    @Test
    void login_wrongPassword() {
        Account account = Account.builder()
                .password("encoded").enabled(true).build();

        when(accountRepository.findByUsername("user")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () ->
                authService.login(new LoginRequest("user", "wrong")));
    }

    @Test
    void refresh_success() {
        when(refreshTokenService.rotate("refresh"))
                .thenReturn(new RefreshTokenService.TokenPair(
                        "access", Instant.now(), "refresh2", Instant.now(), "session"));

        var result = authService.refresh("refresh");

        assertEquals("access", result.accessToken());
        assertNull(result.username());
    }

    @Test
    void logout_success() {
        authService.logout("refresh");
        verify(refreshTokenService).revokeByRawToken("refresh");
    }

    @Test
    void logoutAll_success() {
        AuthPrincipal principal = new AuthPrincipal(1L, "user", Role.USER, "session");

        authService.logoutAll(principal);

        verify(refreshTokenService).revokeAllForAccount(1L);
    }

    @Test
    void logoutAll_invalidPrincipal() {
        assertThrows(UnauthorizedException.class, () -> authService.logoutAll(null));
    }

    @Test
    void getActiveSessions_success() {
        AuthPrincipal principal = new AuthPrincipal(1L, "user", Role.USER, "session");

        RefreshToken token = RefreshToken.builder()
                .sessionId("session")
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(refreshTokenService.getActiveSessions(1L)).thenReturn(List.of(token));

        var result = authService.getActiveSessions(principal);

        assertEquals(1, result.size());
        assertTrue(result.getFirst().currentSession());
    }

    @Test
    void getActiveSessions_invalidPrincipal() {
        assertThrows(UnauthorizedException.class, () -> authService.getActiveSessions(null));
    }

    @Test
    void revokeSession_success() {
        AuthPrincipal principal = new AuthPrincipal(1L, "user", Role.USER, "session");
        RefreshToken token = RefreshToken.builder().sessionId("session").build();

        when(refreshTokenService.getActiveSessions(1L)).thenReturn(List.of(token));

        authService.revokeSession(principal, "session");

        verify(refreshTokenService).revokeSession("session");
    }

    @Test
    void revokeSession_blankSessionId() {
        AuthPrincipal principal = new AuthPrincipal(1L, "user", Role.USER, "session");

        assertThrows(UnauthorizedException.class,
                () -> authService.revokeSession(principal, " "));
    }

    @Test
    void revokeSession_notOwned() {
        AuthPrincipal principal = new AuthPrincipal(1L, "user", Role.USER, "session");

        when(refreshTokenService.getActiveSessions(1L)).thenReturn(List.of());

        assertThrows(UnauthorizedException.class,
                () -> authService.revokeSession(principal, "other"));
    }
}
