package ru.mirea.pethotel.backend.service;

import org.junit.jupiter.api.Test;
import ru.mirea.pethotel.backend.domain.entity.Owner;
import ru.mirea.pethotel.backend.domain.entity.Pet;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.domain.enums.Species;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.OwnerRepository;
import ru.mirea.pethotel.backend.repository.PetRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PetServiceTest {
    private static final long OWNER_ID = 1L;
    private static final long OTHER_OWNER_ID = 2L;
    private static final long PET_ID = 3L;
    private static final long UNKNOWN_ID = 999L;

    private final Owner owner = new Owner("ivan", "Ivan Petrov", "+79991234567");
    private final OwnerRepository ownerRepo = mock(OwnerRepository.class);
    private final PetRepository petRepo = mock(PetRepository.class);
    private final PetService service = new PetService(petRepo, ownerRepo, mock(BookingRepository.class), mock(AuditService.class));

    @Test
    void createsPetForExistingOwner() {
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(petRepo.save(any(Pet.class))).thenAnswer(call -> call.getArgument(0));

        Pet result = service.create(OWNER_ID, "Murka", Species.CAT, EnclosureSize.SMALL);

        assertSame(owner, result.getOwner());
        assertEquals("Murka", result.getName());
        assertEquals(Species.CAT, result.getSpecies());
        assertEquals(EnclosureSize.SMALL, result.getSize());
        verify(petRepo).save(result);
    }

    @Test
    void rejectsCreationForUnknownOwner() {
        when(ownerRepo.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.create(UNKNOWN_ID, "Murka", Species.CAT, EnclosureSize.SMALL));
        verify(petRepo, never()).save(any());
    }

    @Test
    void updatesPetDataAndOwner() {
        Pet pet = new Pet(owner, "Murka", Species.CAT, EnclosureSize.SMALL);
        Owner otherOwner = new Owner("petr", "Petr Sidorov", "+79997654321");
        when(ownerRepo.findById(OTHER_OWNER_ID)).thenReturn(Optional.of(otherOwner));
        when(petRepo.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(petRepo.save(pet)).thenReturn(pet);

        Pet result = service.update(PET_ID, OTHER_OWNER_ID, "Rex", Species.DOG, EnclosureSize.LARGE);

        assertSame(pet, result);
        assertSame(otherOwner, result.getOwner());
        assertEquals("Rex", result.getName());
        assertEquals(Species.DOG, result.getSpecies());
        assertEquals(EnclosureSize.LARGE, result.getSize());
        verify(petRepo).save(pet);
    }

    @Test
    void rejectsUpdateForUnknownPet() {
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(petRepo.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.update(UNKNOWN_ID, OWNER_ID, "Murka", Species.CAT, EnclosureSize.SMALL));
        verify(petRepo, never()).save(any());
    }

    @Test
    void listsPetsForExistingOwner() {
        Pet cat = new Pet(owner, "Murka", Species.CAT, EnclosureSize.SMALL);
        Pet dog = new Pet(owner, "Rex", Species.DOG, EnclosureSize.LARGE);
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(petRepo.findByOwnerId(OWNER_ID)).thenReturn(List.of(cat, dog));

        List<Pet> result = service.getByOwnerId(OWNER_ID);

        assertEquals(List.of(cat, dog), result);
    }

    @Test
    void returnsEmptyListForExistingOwnerWithoutPets() {
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(petRepo.findByOwnerId(OWNER_ID)).thenReturn(List.of());

        List<Pet> result = service.getByOwnerId(OWNER_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void rejectsPetListForUnknownOwner() {
        when(ownerRepo.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getByOwnerId(UNKNOWN_ID));
    }
}
