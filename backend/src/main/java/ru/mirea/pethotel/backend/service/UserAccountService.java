package ru.mirea.pethotel.backend.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.error.UserNameAlreadyExistsException;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.PasswordPolicy;

@Service
public class UserAccountService {

    private final PasswordEncoder passwordEncoder;
    private final UserAccountRepository userAccountRepo;
    private final PasswordPolicy passwordPolicy;
    private final RefreshSessionService refreshSessionService;
    private final AuditService audit;

    public UserAccountService(PasswordEncoder passwordEncoder, UserAccountRepository userAccountRepo, PasswordPolicy passwordPolicy, RefreshSessionService refreshSessionService, AuditService audit) {
        this.passwordEncoder = passwordEncoder;
        this.userAccountRepo = userAccountRepo;
        this.passwordPolicy = passwordPolicy;
        this.refreshSessionService = refreshSessionService;
        this.audit = audit;

    }

    @Transactional
    public UserAccount createUser(String username, String rawPassword, UserRole role) {
        if (userAccountRepo.existsByUsername(username)) {
            throw new UserNameAlreadyExistsException("Имя пользователя " + username + " уже занято");
        }
        passwordPolicy.validate(rawPassword);
        String passwordHash = passwordEncoder.encode(rawPassword);
        UserAccount user = new UserAccount(username, passwordHash, role, true, true);
        UserAccount saved = userAccountRepo.save(user);
        audit.record("CREATE", "USER", saved.getId(), "Создана учётная запись");
        return saved;

    }

    public UserAccount findByUsername(String username) {
        return userAccountRepo.findByUsername(username).orElseThrow(() -> new NotFoundException("Пользователь " + username + " не найден"));
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        UserAccount user = findByUsername(username);
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BadCredentialsException("Неверный старый пароль");
        }
        passwordPolicy.validate(newPassword);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        refreshSessionService.revokeAllSessions(user.getId());
        audit.record("CHANGE_PASSWORD", "USER", user.getId(), "Изменён пароль");
    }

}
