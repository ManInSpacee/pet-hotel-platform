package ru.mirea.pethotel.backend.dto;

import java.util.List;

public record BookingCsvResponse(int validRows, int invalidRows, int created, int updated, List<RowError> errors) {
    public enum Mode {
        CREATE_ONLY, UPDATE_BY_CODE
    }

    public record RowError(long row, String message) {
    }
}
