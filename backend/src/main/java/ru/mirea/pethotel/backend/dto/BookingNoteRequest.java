package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingNoteRequest(@NotBlank @Size(max = 2000) String body, @NotNull Boolean pinned) {
}
