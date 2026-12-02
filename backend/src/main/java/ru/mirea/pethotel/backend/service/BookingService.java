package ru.mirea.pethotel.backend.service;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.domain.entity.Enclosure;
import ru.mirea.pethotel.backend.domain.entity.Pet;
import ru.mirea.pethotel.backend.domain.entity.Tariff;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.dto.BookingFilter;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.EnclosureRepository;
import ru.mirea.pethotel.backend.repository.PetRepository;
import ru.mirea.pethotel.backend.repository.TariffRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private final BookingRepository bookingRepo;
    private final EnclosureRepository enclosureRepo;
    private final PetRepository petRepo;
    private final TariffRepository tariffRepo;
    private final AuditService audit;
    private static final int MIN_DAYS = 2;
    private static final int MAX_DAYS = 30;
    public static final List<BookingStatus> OCCUPYING_STATUSES = List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED);

    public BookingService(BookingRepository bookingRepo, EnclosureRepository enclosureRepo,
                          PetRepository petRepo, TariffRepository tariffRepo, AuditService audit) {
        this.bookingRepo = bookingRepo;
        this.enclosureRepo = enclosureRepo;
        this.petRepo = petRepo;
        this.tariffRepo = tariffRepo;
        this.audit = audit;
    }

    private BigDecimal calculateTotalPrice(Enclosure enclosure, LocalDate start, LocalDate end, boolean specialCare) {
        Tariff tariff = tariffRepo.findByEnclosureSize(enclosure.getSize()).orElseThrow(() -> new NotFoundException("Тариф для размера " + enclosure.getSize() + " не найден"));
        long totalDays = ChronoUnit.DAYS.between(start, end);

        BigDecimal result = tariff.getPricePerDay().multiply(BigDecimal.valueOf(totalDays));
        if (specialCare) {
            return result.multiply(tariff.getSpecialCareCoefficient()).setScale(2, RoundingMode.HALF_UP);
        }
        return result;
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BusinessRuleException("Даты бронирования не могут быть пустыми");
        }
        if (end.isBefore(start)) {
            throw new BusinessRuleException("Дата окончания не может быть раньше даты начала");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Дата начала не может быть в прошлом");
        }
        if (ChronoUnit.DAYS.between(start, end) < MIN_DAYS) {
            throw new BusinessRuleException("Бронирование должно быть не менее " + MIN_DAYS + " дней");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_DAYS) {
            throw new BusinessRuleException("Бронирование должно быть не более " + MAX_DAYS + " дней");
        }
    }


    public List<Enclosure> getAvailableEnclosures(Long petId, LocalDate start, LocalDate end) {

        validateDates(start, end);

        Pet pet = petRepo.findById(petId).orElseThrow(() -> new NotFoundException("Питомец с id " + petId + " не найден"));
        List<Enclosure> allEnclosures = enclosureRepo.findAll();
        return allEnclosures.stream()
                .filter(Enclosure::isActive)
                .filter(enc -> enc.canHost(pet.getSize()))
                .filter(enc -> !bookingRepo.hasOverlappingBookings(enc.getId(), OCCUPYING_STATUSES, start, end, null))
                .collect(Collectors.toList());
    }

    @Transactional
    public Booking changeStatus(UUID bookingId, BookingStatus newStatus, long version) {
        Booking booking = getById(bookingId);

        if (booking.getVersion() != version) {
            throw new ObjectOptimisticLockingFailureException(Booking.class, bookingId);
        }

        if (booking.isArchived()) {
            throw new BusinessRuleException("Невозможно изменить бронирование в архиве");
        }

        if (newStatus == BookingStatus.CANCELLED && booking.getStatus() == BookingStatus.ACCEPTED && !LocalDate.now().isBefore(booking.getStartDate())) {
            throw new BusinessRuleException("Невозможно отменить бронирование, которое уже началось");
        }

        if (!booking.getStatus().canTransitionTo(newStatus)) {
            throw new BusinessRuleException("Невозможно изменить статус бронирования из " + booking.getStatus() + " в " + newStatus);
        }

        booking.setStatus(newStatus);
        audit.record("CHANGE_STATUS", "BOOKING", bookingId, "Новый статус: " + newStatus);
        return booking;
    }

    private Enclosure getAvailableEnclosure(long enclosureId, EnclosureSize petSize, LocalDate start,
                                            LocalDate end, UUID excludeId, boolean lockForWrite) {
        Enclosure enclosure = (lockForWrite ? enclosureRepo.findByIdForUpdate(enclosureId) : enclosureRepo.findById(enclosureId))
                .orElseThrow(() -> new NotFoundException("Вольер с id " + enclosureId + " не найден"));
        if (!enclosure.isActive()) {
            throw new BusinessRuleException("Вольер с id: " + enclosure.getNumber() + " не активен.");
        }
        if (!enclosure.canHost(petSize)) {
            throw new BusinessRuleException("Вольер не подходит для размера питомца");
        }
        if (bookingRepo.hasOverlappingBookings(enclosure.getId(), OCCUPYING_STATUSES, start, end, excludeId)) {
            throw new BusinessRuleException("Вольер уже забронирован на указанный период");
        }
        return enclosure;
    }

    @Transactional
    public Booking create(Long petId, Long enclosureId, LocalDate start, LocalDate end, boolean specialCare, String comment) {
        Booking booking = bookingRepo.save(prepareCreation(petId, enclosureId, start, end, specialCare, comment, true));
        audit.record("CREATE", "BOOKING", booking.getId(), "Создано бронирование");
        return booking;
    }

    void validateImportCreation(Long petId, Long enclosureId, LocalDate start, LocalDate end, boolean specialCare) {
        prepareCreation(petId, enclosureId, start, end, specialCare, null, false);
    }

    private Booking prepareCreation(Long petId, Long enclosureId, LocalDate start, LocalDate end,
                                    boolean specialCare, String comment, boolean lockForWrite) {
        validateDates(start, end);
        Pet pet = petRepo.findById(petId)
                .orElseThrow(() -> new NotFoundException("Питомец с id " + petId + " не найден"));
        Enclosure enclosure = getAvailableEnclosure(enclosureId, pet.getSize(), start, end, null, lockForWrite);
        BigDecimal totalPrice = calculateTotalPrice(enclosure, start, end, specialCare);
        return new Booking(pet, enclosure, start, end, totalPrice, specialCare, comment);
    }

    @Transactional
    public Booking update(UUID id, long enclosureId, LocalDate start, LocalDate end, boolean specialCare,
                          String comment, long version) {
        Booking booking = getById(id);
        if (booking.getVersion() != version) {
            throw new ObjectOptimisticLockingFailureException(Booking.class, id);
        }
        Enclosure enclosure = validateUpdate(booking, enclosureId, start, end, true);
        BigDecimal totalPrice = calculateTotalPrice(enclosure, start, end, specialCare);

        booking.setEnclosure(enclosure);
        booking.setStartDate(start);
        booking.setEndDate(end);
        booking.setSpecialCare(specialCare);
        booking.setTotalPrice(totalPrice);
        booking.setComment(comment);
        audit.record("UPDATE", "BOOKING", id, "Изменено бронирование");
        return booking;
    }

    void validateImportUpdate(Booking booking, long enclosureId, LocalDate start, LocalDate end, boolean specialCare) {
        Enclosure enclosure = validateUpdate(booking, enclosureId, start, end, false);
        calculateTotalPrice(enclosure, start, end, specialCare);
    }

    private Enclosure validateUpdate(Booking booking, long enclosureId, LocalDate start, LocalDate end,
                                     boolean lockForWrite) {
        validateDates(start, end);
        if (booking.isArchived() || !OCCUPYING_STATUSES.contains(booking.getStatus())) {
            throw new BusinessRuleException("Изменить можно только неархивное бронирование со статусом ACCEPTED или PENDING");
        }
        return getAvailableEnclosure(enclosureId, booking.getPet().getSize(), start, end, booking.getId(), lockForWrite);
    }
    public Booking getById(UUID bookingId) {
        return bookingRepo.findById(bookingId).orElseThrow(() -> new NotFoundException("Бронирование с id " + bookingId + " не найдено"));
    }

    public List<Booking> getAll() {
        return bookingRepo.findAll();
    }

    @Transactional
    public void deletePermanently(UUID bookingId) {
        Booking booking = getById(bookingId);

        if (!booking.isArchived()) {
            throw new BusinessRuleException(
                    "Перед окончательным удалением бронирование необходимо архивировать"
            );
        }

        bookingRepo.delete(booking);
        audit.record("DELETE", "BOOKING", bookingId, "Бронирование удалено окончательно");
    }

    public List<Booking> filterByStatus(BookingStatus status) {
        return bookingRepo.findByStatus(status);
    }

    public List<Booking> filterByDateRange(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new BusinessRuleException("Конец периода раньше начала");
        }
        return bookingRepo.findByDateRange(from, to);
    }

    public List<Booking> sortedByStartDate() {
        return bookingRepo.findAll().stream()
                .sorted(Comparator.comparing(Booking::getStartDate))
                .toList();
    }

    public List<Booking> sortedByCreatedAtNewestFirst() {
        return bookingRepo.findAll().stream()
                .sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
                .toList();
    }

    @Transactional
    public void archive(UUID bookingId) {
        Booking booking = getById(bookingId);

        if (booking.isArchived()) {
            return;
        }

        if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.ACCEPTED) {
            throw new BusinessRuleException("Перед бронированием необходимо завершить или отменить бронирование");
        }

        booking.setArchived(true);
        booking.setArchivedAt(LocalDateTime.now());
        audit.record("ARCHIVE", "BOOKING", bookingId, "Бронирование архивировано");
    }

    @Transactional
    public void restore(UUID bookingId) {
        Booking booking = getById(bookingId);
        if (!booking.isArchived()) {
            throw new BusinessRuleException("Бронирование не находится в архиве");
        }
        booking.setArchived(false);
        booking.setArchivedAt(null);
        audit.record("RESTORE", "BOOKING", bookingId, "Бронирование восстановлено");
    }

    public void validatePage(BookingFilter filter, Sort sort) {
        Set<String> allowedSortFields =
                Set.of("startDate", "createdAt", "totalPrice");

        for (Sort.Order order : sort) {
            if (!allowedSortFields.contains(order.getProperty())) {
                throw new BusinessRuleException(
                        "Недопустимое поле сортировки: " + order.getProperty()
                );
            }
        }

        if ((filter.price() == null) != (filter.priceComparison() == null)) {
            throw new BusinessRuleException(
                    "Цена и операция сравнения должны быть указаны вместе"
            );
        }

    }

    public Page<Booking> getPage(BookingFilter filter, Pageable pageable) {
        return getPage(filter, pageable, LocalDate.now());
    }

    Page<Booking> getPage(BookingFilter filter, Pageable pageable, LocalDate today) {
        validatePage(filter, pageable.getSort());
        return bookingRepo.findFiltered(
                Boolean.TRUE.equals(filter.archived()),
                filter.status(),
                filter.enclosureId(),
                filter.specialCare(),
                normalizeFilterText(filter.search()),
                normalizeFilterText(filter.tag()),
                filter.priceComparison() == null
                        ? null : filter.priceComparison().name(),
                filter.price(),
                filter.stage() == null
                        ? null : filter.stage().name(),
                today,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        pageable.getSortOr(Sort.by("startDate")).and(Sort.by("id")))
        );
    }

    private String normalizeFilterText(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }


    @Transactional
    public Booking updateTags(UUID id, Set<String> tags, long version) {
        Booking booking = getById(id);
        if (booking.getVersion() != version) {
            throw new ObjectOptimisticLockingFailureException(Booking.class, id);
        }
        if (booking.isArchived()) {
            throw new BusinessRuleException("Невозможно изменить бронирование в архиве");
        }
        Set<String> normalized = tags.stream().map(String::strip).collect(Collectors.toSet());
        if (normalized.size() > 20 || normalized.stream().anyMatch(tag -> tag.isEmpty() || tag.length() > 20)) {
            throw new BusinessRuleException("Можно указать до 20 непустых тегов длиной до 20 символов");
        }
        if (!booking.getTags().equals(normalized)) {
            booking.getTags().clear();
            booking.getTags().addAll(normalized);
            audit.record("CHANGE_TAGS", "BOOKING", id, "Изменены теги бронирования");
        }
        return booking;
    }

}
