package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;

public record ChangeBookingStatusRequest(
        @NotNull BookingStatus status,
        @NotNull @PositiveOrZero Long version
) {
}