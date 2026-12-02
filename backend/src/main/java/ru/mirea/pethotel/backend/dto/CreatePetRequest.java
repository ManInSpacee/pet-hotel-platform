package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.*;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.domain.enums.Species;

public record CreatePetRequest(
                               @NotNull @Positive Long ownerId,
                               @NotBlank @Size(max = 20) @Pattern(regexp = "\\p{L}+") String name,
                               @NotNull Species species,
                               @NotNull EnclosureSize size) {
}
