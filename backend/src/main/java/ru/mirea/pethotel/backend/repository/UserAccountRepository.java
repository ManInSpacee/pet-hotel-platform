package ru.mirea.pethotel.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByUsername(String username);

    boolean existsByUsername(String username);

}
