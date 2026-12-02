package ru.mirea.pethotel.backend.dto;

import ru.mirea.pethotel.backend.domain.entity.Pet;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.domain.enums.Species;

public record PetResponse(
        Long id,
        Long ownerId,
        String ownerName,
        String name,
        Species species,
        EnclosureSize size
) {
    public static PetResponse from(Pet p) {
        return new PetResponse(
                p.getId(),
                p.getOwner().getId(),
                p.getOwner().getFullName(),
                p.getName(),
                p.getSpecies(),
                p.getSize()
        );
    }
}

