package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;

public record UpdateEnclosureRequest(@NotNull @Positive Integer number, @NotNull EnclosureSize size) {
}
