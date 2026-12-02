package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotNull;

public record ChangeEnclosureActivityRequest(@NotNull Boolean active) {
}
