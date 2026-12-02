package ru.mirea.pethotel.backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.pethotel.backend.domain.entity.BookingNote;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingNoteRepository extends JpaRepository<BookingNote, UUID> {
    @EntityGraph(attributePaths = "author")
    List<BookingNote> findByBookingIdOrderByPinnedDescCreatedAtDescIdAsc(UUID bookingId);

    Optional<BookingNote> findByIdAndBookingId(UUID id, UUID bookingId);
}
