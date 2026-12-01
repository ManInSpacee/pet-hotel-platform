package ru.mirea.pethotel.backend.security;


import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepo;

    public DatabaseUserDetailsService(UserAccountRepository userAccountRepo) {
        this.userAccountRepo = userAccountRepo;
    }

    @Override
    public AccountUserDetails loadUserByUsername(String username) {
        UserAccount user = userAccountRepo.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        return new AccountUserDetails(user);
    }

}
