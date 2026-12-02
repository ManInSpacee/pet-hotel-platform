package ru.mirea.pethotel.backend.dto;
import jakarta.validation.constraints.*;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
public record ResetUserPasswordRequest(@NotBlank String temporaryPassword) {}
