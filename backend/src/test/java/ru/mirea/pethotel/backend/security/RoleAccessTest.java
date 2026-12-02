package ru.mirea.pethotel.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.service.UserAccountService;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class RoleAccessTest {
    @Autowired
    UserAccountService service;

    @Test
    public void run() {
        service.createUser("MANAGER_USER", "Klim.Space070506", UserRole.MANAGER);
    }
}
