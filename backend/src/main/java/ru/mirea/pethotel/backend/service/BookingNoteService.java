package ru.mirea.pethotel.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.BookingNote;
import ru.mirea.pethotel.backend.dto.BookingNoteRequest;
import ru.mirea.pethotel.backend.dto.BookingNoteResponse;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingNoteRepository;

import java.util.List;
import java.util.UUID;

@Service
public class BookingNoteService {
    private final BookingNoteRepository notes;
    private final BookingService bookings;
    private final UserAccountService accounts;
    private final AuditService audit;

    public BookingNoteService(BookingNoteRepository notes, BookingService bookings,
                              UserAccountService accounts, AuditService audit) {
        this.notes = notes;
        this.bookings = bookings;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<BookingNoteResponse> getAll(UUID bookingId) {
        bookings.getById(bookingId);
        return notes.findByBookingIdOrderByPinnedDescCreatedAtDescIdAsc(bookingId).stream()
                .map(BookingNoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingNoteResponse get(UUID bookingId, UUID noteId) {
        return BookingNoteResponse.from(find(bookingId, noteId));
    }

    @Transactional
    public BookingNoteResponse create(UUID bookingId, String username, BookingNoteRequest request) {
        var booking = bookings.getById(bookingId);
        var author = accounts.findByUsername(username);
        var note = notes.save(new BookingNote(booking, author, request.body().strip(), request.pinned()));
        record("CREATE", note, bookingId, "Создана заметка к бронированию ");
        return BookingNoteResponse.from(note);
    }

    @Transactional
    public BookingNoteResponse update(UUID bookingId, UUID noteId, BookingNoteRequest request) {
        var note = find(bookingId, noteId);
        note.edit(request.body().strip(), request.pinned());
        record("UPDATE", note, bookingId, "Изменена заметка к бронированию ");
        return BookingNoteResponse.from(note);
    }

    @Transactional
    public void delete(UUID bookingId, UUID noteId) {
        var note = find(bookingId, noteId);
        notes.delete(note);
        record("DELETE", note, bookingId, "Удалена заметка к бронированию ");
    }

    private BookingNote find(UUID bookingId, UUID noteId) {
        return notes.findByIdAndBookingId(noteId, bookingId)
                .orElseThrow(() -> new NotFoundException("Заметка не найдена"));
    }

    private void record(String event, BookingNote note, UUID bookingId, String description) {
        audit.record(event, "BOOKING_NOTE", note.getId(), description + bookingId);
    }
}
