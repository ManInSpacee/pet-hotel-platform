package ru.mirea.pethotel.backend.service;

import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import ru.mirea.pethotel.backend.domain.entity.RefreshSession;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.IssuedRefreshToken;
import ru.mirea.pethotel.backend.repository.RefreshSessionRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class RefreshSessionService {

    private final long refreshDays;
    private final RefreshSessionRepository refreshSessionRepo;

    public RefreshSessionService(@Value("${app.jwt.refresh-days}") long refreshDays, RefreshSessionRepository refreshSessionRepo) {
        this.refreshDays = refreshDays;
        this.refreshSessionRepo = refreshSessionRepo;
    }

    private final SecureRandom secureRandom = new SecureRandom();

    private String generateRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashSessionToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }

    }

    public IssuedRefreshToken createSession(UserAccount user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(refreshDays, ChronoUnit.DAYS);

        String token = generateRefreshToken();
        String tokenHash = hashSessionToken(token);
        RefreshSession session = new RefreshSession(user, tokenHash, now, expiresAt);
        refreshSessionRepo.save(session);
        return new IssuedRefreshToken(token, expiresAt);
    }

    public RefreshSession validateSession(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadCredentialsException("Недействительная сессия");
        }
        String tokenHash = hashSessionToken(rawToken);
        RefreshSession session = refreshSessionRepo.findByTokenHashForUpdate(tokenHash).orElseThrow(() -> new BadCredentialsException("Сессия не найдена"));
        if (session.getRevokedAt() != null) {
            throw new BadCredentialsException("Сессия отозвана");
        }
        if (!session.getExpiresAt().isAfter(Instant.now())) {
            throw new BadCredentialsException("Сессия истекла");
        }
        return session;
    }

    @Transactional
    public void revokeSession(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        String tokenHash = hashSessionToken(rawToken);
        refreshSessionRepo.findByTokenHash(tokenHash).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.revoke(Instant.now());
            }
        });
    }

    @Transactional
    public void revokeAllSessions(UUID userId) {
        Instant now = Instant.now();
        List<RefreshSession> sessions = refreshSessionRepo.findAllByUser_IdAndRevokedAtIsNull(userId);
        sessions.forEach(s -> s.revoke(now));
    }


}
