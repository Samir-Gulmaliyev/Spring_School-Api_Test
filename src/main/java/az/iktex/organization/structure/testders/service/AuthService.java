package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.RefreshToken;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.response.SessionResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.username().trim();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (accountRepository.existsByUsername(normalizedUsername)) {
            throw new UnauthorizedException(ErrorCode.ACCOUNT_USERNAME_EXISTS, normalizedUsername);
        }
        if (accountRepository.existsByEmail(normalizedEmail)) {
            throw new UnauthorizedException(ErrorCode.ACCOUNT_EMAIL_EXISTS, normalizedEmail);
        }

        Account account = Account.builder()
                .username(normalizedUsername)
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .enabled(true)
                .build();

        Account saved = accountRepository.save(account);
        RefreshTokenService.TokenPair pair = refreshTokenService.issueNewSessionTokens(saved);
        return toAuthResponse(saved, pair);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String loginKey = request.usernameOrEmail().trim();

        Account account = accountRepository.findByUsername(loginKey)
                .or(() -> accountRepository.findByEmail(loginKey.toLowerCase()))
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_BAD_CREDENTIALS));

        if (!account.isEnabled()) {
            throw new UnauthorizedException(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        if (!passwordEncoder.matches(request.password(), account.getPassword())) {
            throw new UnauthorizedException(ErrorCode.AUTH_BAD_CREDENTIALS);
        }

        RefreshTokenService.TokenPair pair = refreshTokenService.issueNewSessionTokens(account);
        return toAuthResponse(account, pair);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.TokenPair rotated = refreshTokenService.rotate(rawRefreshToken);
        return new AuthResponse(
                rotated.accessToken(),
                rotated.accessTokenExpiresAt(),
                rotated.refreshToken(),
                rotated.refreshTokenExpiresAt(),
                "Bearer",
                rotated.sessionId(),
                null,
                null
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeByRawToken(rawRefreshToken);
    }

    @Transactional
    public void logoutAll(AuthPrincipal principal) {
        requirePrincipal(principal);
        refreshTokenService.revokeAllForAccount(principal.accountId());
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(AuthPrincipal principal) {
        requirePrincipal(principal);
        List<RefreshToken> active = refreshTokenService.getActiveSessions(principal.accountId());

        return active.stream()
                .sorted(Comparator.comparing(RefreshToken::getCreatedAt).reversed())
                .map(rt -> new SessionResponse(
                        rt.getSessionId(),
                        rt.getCreatedAt(),
                        rt.getExpiresAt(),
                        rt.getSessionId().equals(principal.sessionId())
                ))
                .toList();
    }

    @Transactional
    public void revokeSession(AuthPrincipal principal, String sessionId) {
        requirePrincipal(principal);
        if (sessionId == null || sessionId.isBlank()) {
            throw new UnauthorizedException(ErrorCode.SESSION_NOT_FOUND);
        }
        List<RefreshToken> active = refreshTokenService.getActiveSessions(principal.accountId());
        boolean ownsSession = active.stream().anyMatch(rt -> sessionId.equals(rt.getSessionId()));
        if (!ownsSession) {
            throw new UnauthorizedException(ErrorCode.SESSION_NOT_FOUND);
        }
        refreshTokenService.revokeSession(sessionId);
    }

    private void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.accountId() == null) {
            throw new UnauthorizedException(ErrorCode.AUTH_UNAUTHORIZED);
        }
    }

    private AuthResponse toAuthResponse(Account account, RefreshTokenService.TokenPair pair) {
        return new AuthResponse(
                pair.accessToken(),
                pair.accessTokenExpiresAt(),
                pair.refreshToken(),
                pair.refreshTokenExpiresAt(),
                "Bearer",
                pair.sessionId(),
                account.getUsername(),
                account.getRole() != null ? account.getRole().name() : null
        );
    }
}