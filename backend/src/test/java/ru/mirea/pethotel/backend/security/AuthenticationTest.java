package ru.mirea.pethotel.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AuthenticationTest {

    @Test
    void TestForSuccessfulAuthentification() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();

        DatabaseUserDetailsService detailsService = new DatabaseUserDetailsService(repository);

        UserAccount user = new UserAccount("admin", encoder.encode("hello"), UserRole.ADMIN, true, true);

        when(repository.findByUsername("admin")).thenReturn(Optional.of(user));


        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(detailsService);
        provider.setPasswordEncoder(encoder);

        UsernamePasswordAuthenticationToken request = UsernamePasswordAuthenticationToken.unauthenticated("admin", "hello");

        Authentication result = provider.authenticate(request);
        assertTrue(result.isAuthenticated());
        assertEquals("admin", result.getName());
    }

    @Test
    void shouldRejectWrongPassword() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();

        DatabaseUserDetailsService detailsService = new DatabaseUserDetailsService(repository);

        UserAccount user = new UserAccount("admin", encoder.encode("hello"), UserRole.ADMIN, true, true);

        when(repository.findByUsername("admin")).thenReturn(Optional.of(user));


        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(detailsService);
        provider.setPasswordEncoder(encoder);

        UsernamePasswordAuthenticationToken request = UsernamePasswordAuthenticationToken.unauthenticated("admin", "hello1");

        assertThrows(BadCredentialsException.class, () -> provider.authenticate(request));
    }


}

