package ru.mirea.pethotel.backend.service;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.repository.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class BookingTagsTest {
    final BookingRepository repo = mock(BookingRepository.class);
    final BookingService service = new BookingService(repo, mock(EnclosureRepository.class),
        mock(PetRepository.class), mock(TariffRepository.class), mock(AuditService.class));
    final UUID id = UUID.randomUUID();
    final Booking booking = mock(Booking.class);
    @Test void staleVersionDoesNotChangeTags() {
        when(repo.findById(id)).thenReturn(Optional.of(booking));
        when(booking.getVersion()).thenReturn(2L);
        assertThrows(ObjectOptimisticLockingFailureException.class,
            () -> service.updateTags(id, Set.of("tag"), 1));
        verify(booking, never()).getTags();
    }
    @Test void archiveDoesNotAllowTagChanges() {
        when(repo.findById(id)).thenReturn(Optional.of(booking));
        when(booking.isArchived()).thenReturn(true);
        assertThrows(BusinessRuleException.class,
            () -> service.updateTags(id, Set.of("tag"), 0));
        verify(booking, never()).getTags();
    }
    @Test void replacesNormalizesAndClearsTags() {
        when(repo.findById(id)).thenReturn(Optional.of(booking));
        Set<String> tags = new HashSet<>(Set.of("old"));
        when(booking.getTags()).thenReturn(tags);
        service.updateTags(id, Set.of(" tag ", "tag"), 0);
        assertEquals(Set.of("tag"), tags);
        service.updateTags(id, Set.of(), 0);
        assertTrue(tags.isEmpty());
    }
}
