package ru.mirea.pethotel.backend.dto;

import ru.mirea.pethotel.backend.domain.enums.BookingStage;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record BookingAnalyticsResponse(long total, long active, long archived, long specialCare,
                                       BigDecimal averagePrice, List<EnclosureCount> byEnclosure,
                                       Map<BookingStatus, Long> byStatus, Map<BookingStage, Long> byStage) {
    public record EnclosureCount(long enclosureId, int enclosureNumber, long count) {
    }
}
