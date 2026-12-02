package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.dto.ChangeEnclosureActivityRequest;
import ru.mirea.pethotel.backend.dto.CreateEnclosureRequest;
import ru.mirea.pethotel.backend.dto.EnclosureResponse;
import ru.mirea.pethotel.backend.dto.UpdateEnclosureRequest;
import ru.mirea.pethotel.backend.service.BookingService;
import ru.mirea.pethotel.backend.service.EnclosureService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/enclosures")
class EnclosureController {
    private final EnclosureService enclosureService;
    private final BookingService bookingService;

    EnclosureController(EnclosureService enclosureService, BookingService bookingService) {
        this.enclosureService = enclosureService;
        this.bookingService = bookingService;
    }

    @GetMapping
    public List<EnclosureResponse> getAllEnclosures() {
        return enclosureService.getAll().stream().map(EnclosureResponse::from).toList();
    }

    @GetMapping("/available")
    public List<EnclosureResponse> getAvailableEnclosures(@RequestParam Long petId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return bookingService.getAvailableEnclosures(petId, startDate, endDate).stream()
                .map(EnclosureResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public EnclosureResponse getEnclosureById(@PathVariable Long id) {
        return EnclosureResponse.from(enclosureService.getById(id));
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public EnclosureResponse createEnclosure(@Valid @RequestBody CreateEnclosureRequest request) {
        return EnclosureResponse.from(enclosureService.create(request.number(), request.size()));
    }

    @PutMapping(value = "/{id}")
    public EnclosureResponse updateEnslosureById( @PathVariable Long id, @Valid @RequestBody UpdateEnclosureRequest request){
        return EnclosureResponse.from(enclosureService.update(id, request.number(), request.size()));
    }

    @PatchMapping(value = "/{id}/active")
    public EnclosureResponse changeEnclosureActivity(@PathVariable Long id, @Valid @RequestBody ChangeEnclosureActivityRequest request){
        return EnclosureResponse.from(enclosureService.changeActivity(id, request.active()));
    }

}
