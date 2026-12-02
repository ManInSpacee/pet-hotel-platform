package ru.mirea.pethotel.backend.security;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.service.UserAccountService;


import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Transactional
@SpringBootTest
@ActiveProfiles("test")
public class UserAccountServiceTest {

    @Autowired
    UserAccountService service;
    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void createUserAccountWithHash() {
        String password = "Integration-Only1!";
        UserAccount user = service.createUser("integrationUser", password, UserRole.ADMIN);
        String passwordHash = user.getPasswordHash();

        assertNotEquals(password, passwordHash);
        assertTrue(passwordEncoder.matches(password, passwordHash));
    }

}
