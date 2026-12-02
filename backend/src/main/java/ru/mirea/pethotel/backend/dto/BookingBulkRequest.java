package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;

import java.util.List;
import java.util.UUID;

public record BookingBulkRequest(@NotEmpty @Size(max = 100) List<@NotNull UUID> ids,
                                 @NotNull Operation operation, BookingStatus status,
                                 @Size(max = 20) String tag) {
    public enum Operation {
        ARCHIVE, RESTORE, CHANGE_STATUS, ADD_TAG, REMOVE_TAG
    }
}
