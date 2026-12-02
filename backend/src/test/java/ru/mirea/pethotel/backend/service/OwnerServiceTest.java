package ru.mirea.pethotel.backend.service;

import org.junit.jupiter.api.Test;
import ru.mirea.pethotel.backend.domain.entity.Owner;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.OwnerRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerServiceTest {
    private static final long OWNER_ID = 1L;
    private static final long UNKNOWN_OWNER_ID = 999L;
    private static final String LOGIN = "ivan";
    private static final String FULL_NAME = "Ivan Petrov";
    private static final String PHONE = "+79991234567";

    private final OwnerRepository ownerRepo = mock(OwnerRepository.class);
    private final OwnerService service = new OwnerService(ownerRepo, mock(BookingRepository.class), mock(AuditService.class));

    @Test
    void createsOwnerWithAvailableLoginAndPhone() {
        when(ownerRepo.save(any(Owner.class))).thenAnswer(call -> call.getArgument(0));

        Owner result = service.create(LOGIN, "Ия Ли", "+7 (999) 123-45-67");

        assertEquals(LOGIN, result.getLogin());
        assertEquals("Ия Ли", result.getFullName());
        assertEquals(PHONE.substring(1), result.getPhone());
        verify(ownerRepo).save(result);
    }

    @Test
    void rejectsCreationWhenLoginIsTaken() {
        when(ownerRepo.existsByLogin(LOGIN)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.create(LOGIN, FULL_NAME, PHONE));
        verify(ownerRepo, never()).save(any());
    }

    @Test
    void rejectsCreationWhenPhoneIsTaken() {
        when(ownerRepo.existsByPhone(PHONE)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.create(LOGIN, FULL_NAME, PHONE));
        verify(ownerRepo, never()).save(any());
    }

    @Test
    void updatesOwnerWithTheirExistingLoginAndPhone() {
        Owner owner = new Owner(LOGIN, FULL_NAME, PHONE);
        String newFullName = "Ivan Nikolaev";
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(ownerRepo.save(owner)).thenReturn(owner);

        Owner result = service.update(OWNER_ID, LOGIN, newFullName, PHONE);

        assertSame(owner, result);
        assertEquals(LOGIN, result.getLogin());
        assertEquals(newFullName, result.getFullName());
        assertEquals(PHONE.substring(1), result.getPhone());
        verify(ownerRepo).existsByLoginAndIdNot(LOGIN, OWNER_ID);
        verify(ownerRepo).existsByPhoneAndIdNot(PHONE, OWNER_ID);
        verify(ownerRepo).save(owner);
    }

    @Test
    void rejectsUpdateWhenLoginBelongsToAnotherOwner() {
        Owner owner = new Owner(LOGIN, FULL_NAME, PHONE);
        String otherLogin = "petr";
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(ownerRepo.existsByLoginAndIdNot(otherLogin, OWNER_ID)).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.update(OWNER_ID, otherLogin, FULL_NAME, PHONE));
        verify(ownerRepo, never()).save(any());
    }

    @Test
    void rejectsUpdateWhenPhoneBelongsToAnotherOwner() {
        Owner owner = new Owner(LOGIN, FULL_NAME, PHONE);
        String otherPhone = "+79997654321";
        when(ownerRepo.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(ownerRepo.existsByPhoneAndIdNot(otherPhone, OWNER_ID)).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.update(OWNER_ID, LOGIN, FULL_NAME, otherPhone));
        verify(ownerRepo, never()).save(any());
    }

    @Test
    void rejectsUpdateForUnknownOwner() {
        when(ownerRepo.findById(UNKNOWN_OWNER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.update(UNKNOWN_OWNER_ID, LOGIN, FULL_NAME, PHONE));
        verify(ownerRepo, never()).save(any());
    }
}
