package ru.mirea.pethotel.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.Enclosure;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.EnclosureRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class EnclosureServiceTest {
    Enclosure enclosure = new Enclosure(15, EnclosureSize.MEDIUM);


    @Test
    void enclosureOff(){
        var bookingRepo = mock(BookingRepository.class);
        var enclosureRepo = mock(EnclosureRepository.class);
        var service = new EnclosureService(bookingRepo, enclosureRepo, mock(AuditService.class));

        when(enclosureRepo.findById(1L)).thenReturn(Optional.of(enclosure));
        when(enclosureRepo.save(enclosure)).thenReturn(enclosure);

        Enclosure result = service.changeActivity(1L, false);
        assertFalse(result.isActive());
    }

    @Test
    void changeActivityThrowsWhenEnclosureDoesNotExist() {
        var bookingRepo = mock(BookingRepository.class);
        var enclosureRepo = mock(EnclosureRepository.class);
        var service = new EnclosureService(bookingRepo, enclosureRepo, mock(AuditService.class));

        when(enclosureRepo.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.changeActivity(999L, false));
        verify(enclosureRepo, never()).save(any());
    }

    @Test
    void updateThrowsWhenNumberBelongsToAnotherEnclosure() {
        var bookingRepo = mock(BookingRepository.class);
        var enclosureRepo = mock(EnclosureRepository.class);
        var service = new EnclosureService(bookingRepo, enclosureRepo, mock(AuditService.class));
        var otherEnclosure = mock(Enclosure.class);

        when(otherEnclosure.getId()).thenReturn(2L);
        when(enclosureRepo.findById(1L)).thenReturn(Optional.of(enclosure));
        when(enclosureRepo.findByNumber(20)).thenReturn(Optional.of(otherEnclosure));

        assertThrows(BusinessRuleException.class, () -> service.update(1L, 20, EnclosureSize.LARGE));
        verify(enclosureRepo, never()).save(any());
    }
}
