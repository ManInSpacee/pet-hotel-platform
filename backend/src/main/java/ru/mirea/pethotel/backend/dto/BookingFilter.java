package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.PositiveOrZero;
import ru.mirea.pethotel.backend.domain.enums.BookingStage;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;
import ru.mirea.pethotel.backend.domain.enums.PriceComparison;

import java.math.BigDecimal;

public record BookingFilter(
        Boolean archived,
        String search,
        BookingStatus status,
        Long enclosureId,
        Boolean specialCare,
        BookingStage stage,
        String tag,
        PriceComparison priceComparison,
        @PositiveOrZero BigDecimal price
) {
}