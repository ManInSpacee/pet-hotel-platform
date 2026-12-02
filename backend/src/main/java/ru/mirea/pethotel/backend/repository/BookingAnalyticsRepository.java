package ru.mirea.pethotel.backend.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;
import ru.mirea.pethotel.backend.dto.BookingAnalyticsResponse.EnclosureCount;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface BookingAnalyticsRepository extends Repository<Booking, UUID> {
    @Query(value = """
            SELECT count(*) AS total,
                   count(*) FILTER (WHERE NOT archived) AS active,
                   count(*) FILTER (WHERE archived) AS archived,
                   count(*) FILTER (WHERE special_care) AS "specialCare",
                   avg(total_price) AS "averagePrice",
                   count(*) FILTER (WHERE status IN ('PENDING','DENIED','CANCELLED')) AS "notApplicable",
                   count(*) FILTER (WHERE status = 'ACCEPTED' AND start_date > :today) AS upcoming,
                   count(*) FILTER (WHERE status = 'ACCEPTED' AND :today BETWEEN start_date AND end_date) AS "inHotel",
                   count(*) FILTER (WHERE status = 'COMPLETED'
                                      OR (status = 'ACCEPTED' AND end_date < :today)) AS finished
            FROM bookings
            """, nativeQuery = true)
    Totals getTotals(LocalDate today);

    @Query("""
            select new ru.mirea.pethotel.backend.dto.BookingAnalyticsResponse$EnclosureCount(
                booking.enclosure.id, booking.enclosure.number, count(booking)
            )
            from Booking booking
            group by booking.enclosure.id, booking.enclosure.number
            order by booking.enclosure.number
            """)
    List<EnclosureCount> groupByEnclosure();

    @Query("""
            select booking.status as status, count(booking) as count
            from Booking booking
            group by booking.status
            """)
    List<StatusCount> groupByStatus();

    interface Totals {
        long getTotal();
        long getActive();
        long getArchived();
        long getSpecialCare();
        BigDecimal getAveragePrice();
        long getNotApplicable();
        long getUpcoming();
        long getInHotel();
        long getFinished();
    }

    interface StatusCount {
        BookingStatus getStatus();
        long getCount();
    }
}
