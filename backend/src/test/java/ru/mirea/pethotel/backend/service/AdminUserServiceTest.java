package ru.mirea.pethotel.backend.service;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.dto.*;
import ru.mirea.pethotel.backend.error.*;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.PasswordPolicy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminUserServiceTest {
    final UserAccountRepository users = mock(UserAccountRepository.class);
    final UserAccountService accounts = mock(UserAccountService.class);
    final RefreshSessionService sessions = mock(RefreshSessionService.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final AdminUserService service = new AdminUserService(users, accounts, sessions, new PasswordPolicy(), encoder, mock(AuditService.class));
    final UUID id = UUID.randomUUID();
    final UserAccount user = new UserAccount("manager", "oldHash", UserRole.MANAGER, true, false);

    @Test void resetRequiresPasswordChangeAndRevokesSessions() {
        when(users.findByIdForUpdate(id)).thenReturn(Optional.of(user));
        when(encoder.encode("Temporary123!")).thenReturn("newHash");
        user.setFailedLoginAttempts(4);
        service.resetPassword(id, new ResetUserPasswordRequest("Temporary123!"));
        assertEquals("newHash", user.getPasswordHash());
        assertTrue(user.isMustChangePassword());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
        verify(sessions).revokeAllSessions(id);
    }

    @Test void weakPasswordDoesNotChangeAccount() {
        assertThrows(BusinessRuleException.class,
            () -> service.resetPassword(id, new ResetUserPasswordRequest("short")));
        verifyNoInteractions(users, encoder, sessions);
    }

    @Test void disablingAccountRevokesSessions() {
        when(users.findByIdForUpdate(id)).thenReturn(Optional.of(user));
        service.update(id, new UpdateUserRequest("manager", "Manager", UserRole.MANAGER, false));
        assertFalse(user.isEnabled());
        verify(sessions).revokeAllSessions(id);
    }

    @Test void duplicateUsernameDoesNotChangeAccount() {
        when(users.findByIdForUpdate(id)).thenReturn(Optional.of(user));
        UserAccount existing = mock(UserAccount.class);
        when(existing.getId()).thenReturn(UUID.randomUUID());
        when(users.findByUsername("taken")).thenReturn(Optional.of(existing));
        assertThrows(UserNameAlreadyExistsException.class,
            () -> service.update(id, new UpdateUserRequest("taken", "Name", UserRole.VIEWER, true)));
        assertEquals("manager", user.getUsername());
        verifyNoInteractions(sessions);
    }
}
