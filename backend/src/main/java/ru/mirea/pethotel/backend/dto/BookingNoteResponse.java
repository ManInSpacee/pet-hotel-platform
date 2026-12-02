package ru.mirea.pethotel.backend.dto;

import ru.mirea.pethotel.backend.domain.entity.BookingNote;

import java.time.Instant;
import java.util.UUID;

public record BookingNoteResponse(UUID id, UUID bookingId, UUID authorId, String authorName, String body,
                                  boolean pinned, Instant createdAt, Instant updatedAt) {
    public static BookingNoteResponse from(BookingNote note) {
        return new BookingNoteResponse(note.getId(), note.getBooking().getId(), note.getAuthor().getId(),
                note.getAuthor().getDisplayName(), note.getBody(), note.isPinned(), note.getCreatedAt(),
                note.getUpdatedAt());
    }
}
