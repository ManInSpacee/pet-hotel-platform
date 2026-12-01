package ru.mirea.pethotel.backend;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.DatabaseUserDetailsService;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PasswordTest {
    @Test
    public void returnUserDetails() {

        UserAccountRepository userAccountRepo = mock(UserAccountRepository.class);
        DatabaseUserDetailsService service = new DatabaseUserDetailsService(userAccountRepo);
        UserAccount user = new UserAccount("admin", "hash-password", UserRole.ADMIN, true, true);
        when(userAccountRepo.findByUsername("admin")).thenReturn(Optional.of(user));
        UserDetails details = service.loadUserByUsername("admin");
    }


}
