package ru.mirea.pethotel.backend.service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import ru.mirea.pethotel.backend.domain.entity.RefreshSession;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.AuthResult;
import ru.mirea.pethotel.backend.dto.IssuedRefreshToken;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.JwtService;

import java.time.Instant;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AuditService audit;
    private final JwtService jwtService;
    private final RefreshSessionService refreshSessionService;
    private final LoginAttemptService loginAttemptService;
    private final UserAccountRepository userAccountRepo;

    AuthService(
            AuthenticationManager authenticationManager,
            AuditService audit,
            JwtService jwtService,
            RefreshSessionService refreshSessionService,
            LoginAttemptService loginAttemptService, UserAccountRepository userAccountRepo) {
        this.authenticationManager = authenticationManager;
        this.audit = audit;
        this.jwtService = jwtService;
        this.refreshSessionService = refreshSessionService;
        this.loginAttemptService = loginAttemptService;
        this.userAccountRepo = userAccountRepo;
    }

    @Transactional
    public AuthResult login(String username, String rawPassword) {

        Authentication authentication;
        UsernamePasswordAuthenticationToken request = UsernamePasswordAuthenticationToken.unauthenticated(username, rawPassword);
        UserAccount user = userAccountRepo.findByUsername(username).orElseThrow(() -> new BadCredentialsException("Не удалось выполнить вход"));

        if (loginAttemptService.isLocked(user)) {
            throw new BadCredentialsException("Не удалось выполнить вход");
        }

        try {
            authentication = authenticationManager.authenticate(request);
        } catch (BadCredentialsException e) {
            loginAttemptService.recordFailure(user.getId());
            throw e;
        } catch (AccountStatusException e) {
            throw new BadCredentialsException("Не удалось выполнить вход");
        }
        loginAttemptService.recordSuccess(user.getId());
        String accessToken = jwtService.generateToken(authentication.getName());
        IssuedRefreshToken refreshToken = refreshSessionService.createSession(user);
        audit.recordLogin(user);
        return new AuthResult(accessToken, refreshToken);
    }

    public void logout(String rawToken) {
        refreshSessionService.revokeSession(rawToken);
    }

    @Transactional
    public AuthResult refresh(String rawToken) {
        RefreshSession session = refreshSessionService.validateSession(rawToken);
        UserAccount user = session.getUser();
        if (!user.isEnabled()) {
            throw new BadCredentialsException("Учётная запись отключена");
        }
        session.revoke(Instant.now());
        String accessToken = jwtService.generateToken(user.getUsername());
        IssuedRefreshToken refreshToken = refreshSessionService.createSession(user);
        return new AuthResult(accessToken, refreshToken);
    }
}
