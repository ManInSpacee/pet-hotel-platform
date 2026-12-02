package ru.mirea.pethotel.backend.dto;
import jakarta.validation.constraints.*;
import java.util.Set;
public record UpdateBookingTagsRequest(
    @NotNull @Size(max = 20) Set<@NotBlank @Size(max = 20) String> tags,
    @NotNull @PositiveOrZero Long version
) {}
