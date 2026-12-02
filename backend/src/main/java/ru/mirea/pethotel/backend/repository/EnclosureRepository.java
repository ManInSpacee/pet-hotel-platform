package ru.mirea.pethotel.backend.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.mirea.pethotel.backend.domain.entity.Enclosure;

import java.util.Optional;

public interface EnclosureRepository extends JpaRepository<Enclosure, Long> {
    Optional<Enclosure> findByNumber(int number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select enclosure from Enclosure enclosure where enclosure.id = :id")
    Optional<Enclosure> findByIdForUpdate(long id);
}
