package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.dto.*;
import ru.mirea.pethotel.backend.service.BookingService;

import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public Page<BookingResponse> getAllBookings(
            @Valid @ModelAttribute BookingFilter filter,
            @PageableDefault(size = 20, sort = "startDate") Pageable pageable
    ) {
        return bookingService.getPage(filter, pageable)
                .map(BookingResponse::from);

    }

    @GetMapping("/{id}")
    public BookingResponse getById(@PathVariable UUID id) {
        return BookingResponse.from(bookingService.getById(id));
    }

    @PutMapping("/{id}")
    public BookingResponse updateBooking(@PathVariable UUID id, @Valid @RequestBody UpdateBookingRequest request) {
        Booking booking = bookingService.update(
                id,
                request.enclosureId(),
                request.startDate(),
                request.endDate(),
                request.specialCare(),
                request.comment(),
                request.version()
        );
        return BookingResponse.from(booking);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping()
    public BookingResponse createBooking(@Valid @RequestBody CreateBookingRequest request) {
        Booking booking = bookingService.create(
                request.petId(),
                request.enclosureId(),
                request.startDate(),
                request.endDate(),
                request.specialCare(),
                request.comment());
        return BookingResponse.from(booking);
    }

    @PatchMapping(("/{id}/status"))
    public BookingResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody ChangeBookingStatusRequest request) {
        return BookingResponse.from(bookingService.changeStatus(id, request.status(), request.version()));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{id}")
    public void archiveBooking(@PathVariable UUID id) {
        bookingService.archive(id);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{id}/permanent")
    public void deleteBookingPermanently(@PathVariable UUID id) {
        bookingService.deletePermanently(id);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/{id}/restore")
    public void restoreBooking(@PathVariable UUID id) {
        bookingService.restore(id);
    }

    @PutMapping("/{id}/tags")
    public BookingResponse updateTags(@PathVariable UUID id,
            @Valid @RequestBody UpdateBookingTagsRequest request) {
        return BookingResponse.from(bookingService.updateTags(id, request.tags(), request.version()));
    }

}