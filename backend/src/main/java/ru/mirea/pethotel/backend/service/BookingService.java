package ru.mirea.pethotel.backend.service;


import org.springframework.data.domain.Page;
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
    private static final int MIN_DAYS = 2;
    private static final int MAX_DAYS = 30;
    public static final List<BookingStatus> OCCUPYING_STATUSES = List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED);

    public BookingService(BookingRepository bookingRepo, EnclosureRepository enclosureRepo, PetRepository petRepo, TariffRepository tariffRepo) {
        this.bookingRepo = bookingRepo;
        this.enclosureRepo = enclosureRepo;
        this.petRepo = petRepo;
        this.tariffRepo = tariffRepo;
    }

    private BigDecimal calculateTotalPrice(Enclosure enclosure, LocalDate start, LocalDate end, boolean specialCare) {
        Tariff tariff = tariffRepo.findByEnclosureSize(enclosure.getSize()).orElseThrow(() -> new NotFoundException("РўР°СЂРёС„ РґР»СЏ СЂР°Р·РјРµСЂР° " + enclosure.getSize() + " РЅРµ РЅР°Р№РґРµРЅ"));
        long totalDays = ChronoUnit.DAYS.between(start, end);

        BigDecimal result = tariff.getPricePerDay().multiply(BigDecimal.valueOf(totalDays));
        if (specialCare) {
            return result.multiply(tariff.getSpecialCareCoefficient()).setScale(2, RoundingMode.HALF_UP);
        }
        return result;
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BusinessRuleException("Р”Р°С‚С‹ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёСЏ РЅРµ РјРѕРіСѓС‚ Р±С‹С‚СЊ РїСѓСЃС‚С‹РјРё");
        }
        if (end.isBefore(start)) {
            throw new BusinessRuleException("Р”Р°С‚Р° РѕРєРѕРЅС‡Р°РЅРёСЏ РЅРµ РјРѕР¶РµС‚ Р±С‹С‚СЊ СЂР°РЅСЊС€Рµ РґР°С‚С‹ РЅР°С‡Р°Р»Р°");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Р”Р°С‚Р° РЅР°С‡Р°Р»Р° РЅРµ РјРѕР¶РµС‚ Р±С‹С‚СЊ РІ РїСЂРѕС€Р»РѕРј");
        }
        if (ChronoUnit.DAYS.between(start, end) < MIN_DAYS) {
            throw new BusinessRuleException("Р‘СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РґРѕР»Р¶РЅРѕ Р±С‹С‚СЊ РЅРµ РјРµРЅРµРµ " + MIN_DAYS + " РґРЅРµР№");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_DAYS) {
            throw new BusinessRuleException("Р‘СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РґРѕР»Р¶РЅРѕ Р±С‹С‚СЊ РЅРµ Р±РѕР»РµРµ " + MAX_DAYS + " РґРЅРµР№");
        }
    }


    public List<Enclosure> getAvailableEnclosures(Long petId, LocalDate start, LocalDate end) {

        validateDates(start, end);

        Pet pet = petRepo.findById(petId).orElseThrow(() -> new NotFoundException("РџРёС‚РѕРјРµС† СЃ id " + petId + " РЅРµ РЅР°Р№РґРµРЅ"));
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
            throw new BusinessRuleException("РќРµРІРѕР·РјРѕР¶РЅРѕ РёР·РјРµРЅРёС‚СЊ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РІ Р°СЂС…РёРІРµ");
        }

        if (newStatus == BookingStatus.CANCELLED && booking.getStatus() == BookingStatus.ACCEPTED && !LocalDate.now().isBefore(booking.getStartDate())) {
            throw new BusinessRuleException("РќРµРІРѕР·РјРѕР¶РЅРѕ РѕС‚РјРµРЅРёС‚СЊ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёРµ, РєРѕС‚РѕСЂРѕРµ СѓР¶Рµ РЅР°С‡Р°Р»РѕСЃСЊ");
        }

        if (!booking.getStatus().canTransitionTo(newStatus)) {
            throw new BusinessRuleException("РќРµРІРѕР·РјРѕР¶РЅРѕ РёР·РјРµРЅРёС‚СЊ СЃС‚Р°С‚СѓСЃ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёСЏ РёР· " + booking.getStatus() + " РІ " + newStatus);
        }

        booking.setStatus(newStatus);
        return bookingRepo.save(booking);
    }

    private Enclosure getAvailableEnclosure(long enclosureId, EnclosureSize petSize, LocalDate start, LocalDate end, UUID excludeId) {
        Enclosure enclosure = enclosureRepo.findById(enclosureId).orElseThrow(() -> new NotFoundException("Р’РѕР»СЊРµСЂ СЃ id " + enclosureId + " РЅРµ РЅР°Р№РґРµРЅ"));
        if (!enclosure.isActive()) {
            throw new BusinessRuleException("Р’РѕР»СЊРµСЂ СЃ id: " + enclosure.getNumber() + " РЅРµ Р°РєС‚РёРІРµРЅ.");
        }
        if (!enclosure.canHost(petSize)) {
            throw new BusinessRuleException("Р’РѕР»СЊРµСЂ РЅРµ РїРѕРґС…РѕРґРёС‚ РґР»СЏ СЂР°Р·РјРµСЂР° РїРёС‚РѕРјС†Р°");
        }
        if (bookingRepo.hasOverlappingBookings(enclosure.getId(), OCCUPYING_STATUSES, start, end, excludeId)) {
            throw new BusinessRuleException("Р’РѕР»СЊРµСЂ СѓР¶Рµ Р·Р°Р±СЂРѕРЅРёСЂРѕРІР°РЅ РЅР° СѓРєР°Р·Р°РЅРЅС‹Р№ РїРµСЂРёРѕРґ");
        }
        return enclosure;
    }

    public Booking create(Long petId, Long enclosureId, LocalDate start, LocalDate end, boolean specialCare, String comment) {

        validateDates(start, end);
        Pet pet = petRepo.findById(petId).orElseThrow(() -> new NotFoundException("РџРёС‚РѕРјРµС† СЃ id " + petId + " РЅРµ РЅР°Р№РґРµРЅ"));
        Enclosure enclosure = getAvailableEnclosure(enclosureId, pet.getSize(), start, end, null);
        BigDecimal totalPrice = calculateTotalPrice(enclosure, start, end, specialCare);

        return bookingRepo.save(new Booking(pet, enclosure, start, end, totalPrice, specialCare, comment));
    }

    public Booking update(UUID id, long enclosureId, LocalDate start, LocalDate end, boolean specialCare, String comment, long version) {
        validateDates(start, end);
        Booking booking = getById(id);
        if (booking.getStatus() != BookingStatus.ACCEPTED && booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Р‘СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РјРѕР¶РЅРѕ РёР·РјРµРЅРёС‚СЊ С‚РѕР»СЊРєРѕ Сѓ Р·Р°РїРёСЃРµР№ СЃРѕ СЃС‚Р°С‚СѓСЃРѕРј ACCEPTED, PENDING");
        }
        if (booking.getVersion() != version) {
            throw new ObjectOptimisticLockingFailureException(Booking.class, id);
        }
        Enclosure enclosure = getAvailableEnclosure(enclosureId, booking.getPet().getSize(), start, end, id);
        BigDecimal totalPrice = calculateTotalPrice(enclosure, start, end, specialCare);

        booking.setEnclosure(enclosure);
        booking.setStartDate(start);
        booking.setEndDate(end);
        booking.setSpecialCare(specialCare);
        booking.setTotalPrice(totalPrice);
        booking.setComment(comment);

        return bookingRepo.save(booking);

    }

    public Booking getById(UUID bookingId) {
        return bookingRepo.findById(bookingId).orElseThrow(() -> new NotFoundException("Р‘СЂРѕРЅРёСЂРѕРІР°РЅРёРµ СЃ id " + bookingId + " РЅРµ РЅР°Р№РґРµРЅРѕ"));
    }

    public List<Booking> getAll() {
        return bookingRepo.findAll();
    }

    @Transactional
    public void deletePermanently(UUID bookingId) {
        Booking booking = getById(bookingId);

        if (!booking.isArchived()) {
            throw new BusinessRuleException(
                    "РџРµСЂРµРґ РѕРєРѕРЅС‡Р°С‚РµР»СЊРЅС‹Рј СѓРґР°Р»РµРЅРёРµРј Р±СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РЅРµРѕР±С…РѕРґРёРјРѕ Р°СЂС…РёРІРёСЂРѕРІР°С‚СЊ"
            );
        }

        bookingRepo.delete(booking);
    }

    public List<Booking> filterByStatus(BookingStatus status) {
        return bookingRepo.findByStatus(status);
    }

    public List<Booking> filterByDateRange(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new BusinessRuleException("РљРѕРЅРµС† РїРµСЂРёРѕРґР° СЂР°РЅСЊС€Рµ РЅР°С‡Р°Р»Р°");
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
            throw new BusinessRuleException("РџРµСЂРµРґ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёРµРј РЅРµРѕР±С…РѕРґРёРјРѕ Р·Р°РІРµСЂС€РёС‚СЊ РёР»Рё РѕС‚РјРµРЅРёС‚СЊ Р±СЂРѕРЅРёСЂРѕРІР°РЅРёРµ");
        }

        booking.setArchived(true);
        booking.setArchivedAt(LocalDateTime.now());
    }

    @Transactional
    public void restore(UUID bookingId) {
        Booking booking = getById(bookingId);
        if (!booking.isArchived()) {
            throw new BusinessRuleException("Р‘СЂРѕРЅРёСЂРѕРІР°РЅРёРµ РЅРµ РЅР°С…РѕРґРёС‚СЃСЏ РІ Р°СЂС…РёРІРµ");
        }
        booking.setArchived(false);
        booking.setArchivedAt(null);
    }

    public Page<Booking> getPage(BookingFilter filter, Pageable pageable) {
        Set<String> allowedSortFields =
                Set.of("startDate", "createdAt", "totalPrice");

        for (Sort.Order order : pageable.getSort()) {
            if (!allowedSortFields.contains(order.getProperty())) {
                throw new BusinessRuleException(
                        "РќРµРґРѕРїСѓСЃС‚РёРјРѕРµ РїРѕР»Рµ СЃРѕСЂС‚РёСЂРѕРІРєРё: " + order.getProperty()
                );
            }
        }

        if ((filter.price() == null) != (filter.priceComparison() == null)) {
            throw new BusinessRuleException(
                    "Р¦РµРЅР° Рё РѕРїРµСЂР°С†РёСЏ СЃСЂР°РІРЅРµРЅРёСЏ РґРѕР»Р¶РЅС‹ Р±С‹С‚СЊ СѓРєР°Р·Р°РЅС‹ РІРјРµСЃС‚Рµ"
            );
        }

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
                LocalDate.now(),
                pageable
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
        booking.getTags().clear();
        booking.getTags().addAll(normalized);
        return booking;
    }

}
