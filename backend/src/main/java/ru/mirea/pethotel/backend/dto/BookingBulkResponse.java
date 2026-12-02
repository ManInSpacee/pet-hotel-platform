package ru.mirea.pethotel.backend.dto;

import java.util.List;
import java.util.UUID;

public record BookingBulkResponse(List<UUID> successful, List<Failure> errors) {
    public record Failure(UUID id, int status, String message) {
    }
}
