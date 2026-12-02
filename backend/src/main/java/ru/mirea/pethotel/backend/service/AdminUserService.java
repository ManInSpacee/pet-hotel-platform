package ru.mirea.pethotel.backend.service;

import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.*;
import ru.mirea.pethotel.backend.error.*;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.PasswordPolicy;

@Service
public class AdminUserService {
    private final UserAccountRepository users;
    private final UserAccountService accounts;
    private final RefreshSessionService sessions;
    private final PasswordPolicy policy;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public AdminUserService(UserAccountRepository users, UserAccountService accounts,
            RefreshSessionService sessions, PasswordPolicy policy, PasswordEncoder encoder, AuditService audit) {
        this.users = users;
        this.accounts = accounts;
        this.sessions = sessions;
        this.policy = policy;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getPage(Pageable pageable) {
        Set<String> allowed = Set.of("username", "displayName", "role", "enabled", "id");
        pageable.getSort().forEach(order -> {
            if (!allowed.contains(order.getProperty())) {
                throw new BusinessRuleException("Недопустимое поле сортировки: " + order.getProperty());
            }
        });
        return users.findAll(pageable).map(AdminUserResponse::from);
    }

    @Transactional
    public AdminUserResponse create(CreateUserRequest request) {
        UserAccount user = accounts.createUser(request.username(), request.temporaryPassword(), request.role());
        user.setDisplayName(request.displayName().strip());
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse update(UUID id, UpdateUserRequest request) {
        UserAccount user = getForUpdate(id);
        users.findByUsername(request.username()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new UserNameAlreadyExistsException("Логин уже занят");
            }
        });
        boolean accessChanged = !user.getUsername().equals(request.username())
                || user.getRole() != request.role() || user.isEnabled() != request.enabled();
        user.setUsername(request.username());
        user.setDisplayName(request.displayName().strip());
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        if (accessChanged) sessions.revokeAllSessions(id);
        audit.record("UPDATE", "USER", id, "Изменена учётная запись");
        return AdminUserResponse.from(user);
    }

    @Transactional
    public void resetPassword(UUID id, ResetUserPasswordRequest request) {
        policy.validate(request.temporaryPassword());
        UserAccount user = getForUpdate(id);
        user.setPasswordHash(encoder.encode(request.temporaryPassword()));
        user.setMustChangePassword(true);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        sessions.revokeAllSessions(id);
        audit.record("RESET_PASSWORD", "USER", id, "Сброшен пароль учётной записи");
    }

    private UserAccount getForUpdate(UUID id) {
        return users.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
