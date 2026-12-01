package ru.mirea.pethotel.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.service.UserAccountService;

@Component
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final UserAccountService userAccountService;
    private final UserAccountRepository userAccountRepository;
    private final String username;
    private final String password;

    public BootstrapAdminInitializer(
            UserAccountService userAccountService,
            UserAccountRepository userAccountRepository,
            @Value("${app.bootstrap.username}") String username,
            @Value("${app.bootstrap.password}") String password
    ) {
        this.userAccountService = userAccountService;
        this.userAccountRepository = userAccountRepository;
        this.username = username;
        this.password = password;
    }


    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (userAccountRepository.count() > 0) return;
        userAccountService.createUser(username, password, UserRole.ADMIN);
    }
}
