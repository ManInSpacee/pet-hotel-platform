package ru.mirea.pethotel.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.pethotel.backend.dto.BookingAnalyticsResponse;
import ru.mirea.pethotel.backend.service.BookingAnalyticsService;

@RestController
@RequestMapping("/api/analytics")
public class BookingAnalyticsController {
    private final BookingAnalyticsService analytics;

    public BookingAnalyticsController(BookingAnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/summary")
    public BookingAnalyticsResponse summary() {
        return analytics.summary();
    }
}
