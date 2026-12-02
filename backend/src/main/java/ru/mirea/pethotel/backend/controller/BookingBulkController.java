package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.pethotel.backend.dto.BookingBulkRequest;
import ru.mirea.pethotel.backend.dto.BookingBulkResponse;
import ru.mirea.pethotel.backend.service.BookingBulkService;

@RestController
@RequestMapping("/api/bookings/bulk")
public class BookingBulkController {
    private final BookingBulkService bookings;

    public BookingBulkController(BookingBulkService bookings) {
        this.bookings = bookings;
    }

    @PostMapping
    public BookingBulkResponse apply(@Valid @RequestBody BookingBulkRequest request) {
        return bookings.apply(request);
    }
}
