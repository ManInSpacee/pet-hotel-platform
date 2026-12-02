package ru.mirea.pethotel.backend.controller;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.pethotel.backend.dto.BookingCsvResponse;
import ru.mirea.pethotel.backend.dto.BookingCsvResponse.Mode;
import ru.mirea.pethotel.backend.dto.BookingFilter;
import ru.mirea.pethotel.backend.service.BookingCsvService;

import java.io.IOException;

@RestController
@RequestMapping("/api/bookings")
public class BookingCsvController {
    private final BookingCsvService csv;

    public BookingCsvController(BookingCsvService csv) {
        this.csv = csv;
    }

    @GetMapping("/export")
    @ApiResponse(responseCode = "200",
            content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")))
    public void export(@Valid @ModelAttribute BookingFilter filter,
                       @PageableDefault(sort = "startDate") Pageable pageable, HttpServletResponse response)
            throws IOException {
        csv.validateExport(filter, pageable.getSort());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bookings.csv");
        csv.export(filter, pageable.getSort(), response.getOutputStream());
    }

    @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BookingCsvResponse preview(@RequestParam Mode mode, @RequestPart("file") MultipartFile file) {
        return csv.preview(file, mode);
    }

    @PostMapping(value = "/import/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BookingCsvResponse apply(@RequestParam Mode mode, @RequestPart("file") MultipartFile file) {
        return csv.apply(file, mode);
    }
}
