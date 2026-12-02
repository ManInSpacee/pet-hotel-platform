package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.pethotel.backend.dto.BookingNoteRequest;
import ru.mirea.pethotel.backend.dto.BookingNoteResponse;
import ru.mirea.pethotel.backend.service.BookingNoteService;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bookings/{bookingId}/notes")
public class BookingNoteController {
    private final BookingNoteService notes;

    public BookingNoteController(BookingNoteService notes) {
        this.notes = notes;
    }

    @GetMapping
    public List<BookingNoteResponse> getAll(@PathVariable UUID bookingId) {
        return notes.getAll(bookingId);
    }

    @GetMapping("/{noteId}")
    public BookingNoteResponse get(@PathVariable UUID bookingId, @PathVariable UUID noteId) {
        return notes.get(bookingId, noteId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingNoteResponse create(@PathVariable UUID bookingId, Principal principal,
                                      @Valid @RequestBody BookingNoteRequest request) {
        return notes.create(bookingId, principal.getName(), request);
    }

    @PutMapping("/{noteId}")
    public BookingNoteResponse update(@PathVariable UUID bookingId, @PathVariable UUID noteId,
                                      @Valid @RequestBody BookingNoteRequest request) {
        return notes.update(bookingId, noteId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID bookingId, @PathVariable UUID noteId) {
        notes.delete(bookingId, noteId);
    }
}
