package ru.mirea.pethotel.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.enums.BookingStage;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;
import ru.mirea.pethotel.backend.dto.BookingAnalyticsResponse;
import ru.mirea.pethotel.backend.repository.BookingAnalyticsRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

@Service
public class BookingAnalyticsService {
    private final BookingAnalyticsRepository bookings;

    public BookingAnalyticsService(BookingAnalyticsRepository bookings) {
        this.bookings = bookings;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BookingAnalyticsResponse summary() {
        var totals = bookings.getTotals(LocalDate.now());
        var statuses = new EnumMap<BookingStatus, Long>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            statuses.put(status, 0L);
        }
        for (var group : bookings.groupByStatus()) {
            statuses.put(group.getStatus(), group.getCount());
        }
        BigDecimal average = totals.getAveragePrice();
        return new BookingAnalyticsResponse(totals.getTotal(), totals.getActive(), totals.getArchived(),
                totals.getSpecialCare(), average == null ? null : average.setScale(2, RoundingMode.HALF_UP),
                bookings.groupByEnclosure(), statuses,
                Map.of(BookingStage.NOT_APPLICABLE, totals.getNotApplicable(), BookingStage.UPCOMING, totals.getUpcoming(),
                        BookingStage.IN_HOTEL, totals.getInHotel(), BookingStage.FINISHED, totals.getFinished()));
    }
}
