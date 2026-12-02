//package ru.mirea.pethotel.backend.security;
//
//
//import jakarta.transaction.Transactional;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.authentication.BadCredentialsException;
//import org.springframework.security.authentication.DisabledException;
//import org.springframework.security.core.Authentication;
//import ru.mirea.pethotel.backend.domain.entity.UserAccount;
//import ru.mirea.pethotel.backend.domain.enums.UserRole;
//import ru.mirea.pethotel.backend.service.AuthService;
//import ru.mirea.pethotel.backend.service.UserAccountService;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//@Transactional
//public class AuthenticationServiceTest {
//    @Autowired
//    private UserAccountService userAccountService;
//    @Autowired
//    private AuthService authService;
//
//    @Test
/// /    public void shouldAcceptIfAuthenticationSuccessful() {
/// /        UserAccount user = userAccountService.createUser("admin", "hello", UserRole.ADMIN);
/// /        Authentication result = authService.login(user.getUsername(), "hello");
/// /        assertTrue(result.isAuthenticated());
/// /        assertEquals(user.getUsername(), result.getName());
/// /    }
/// /
/// /    @Test
/// /    public void shouldRejectIfPasswordIsWrong() {
/// /        UserAccount user = userAccountService.createUser("admin", "hello", UserRole.ADMIN);
/// /        assertThrows(BadCredentialsException.class, () -> authService.login(user.getUsername(), "NOPE"));
/// /    }
/// /
/// /    @Test
/// /    public void shouldRejectIfAccountIsDisabled() {
/// /        UserAccount user = userAccountService.createUser("admin", "hello", UserRole.ADMIN);
/// /        user.setEnabled(false);
/// /        assertThrows(DisabledException.class, () -> authService.login(user.getUsername(), "hello"));
/// /    }
//
//}
