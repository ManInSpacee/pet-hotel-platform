package ru.mirea.pethotel.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class LoginAttemptService {


    private final UserAccountRepository userAccountRepo;

    public LoginAttemptService(UserAccountRepository userAccountRepo) {
        this.userAccountRepo = userAccountRepo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(UUID userId) {

        Instant now = Instant.now();

        UserAccount user = userAccountRepo
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
        if (user.getFailedLoginAttempts() >= 5) {
            user.setLockedUntil(now.plus(5, ChronoUnit.MINUTES));
        }
    }

    public boolean isLocked(UserAccount user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(UUID userId) {
        UserAccount user = userAccountRepo
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        user.setLockedUntil(null);
        user.setFailedLoginAttempts(0);
    }

}
