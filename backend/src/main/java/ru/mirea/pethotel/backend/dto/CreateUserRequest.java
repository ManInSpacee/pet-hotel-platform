package ru.mirea.pethotel.backend.dto;
import jakarta.validation.constraints.*;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
public record CreateUserRequest(@NotBlank @Size(max=20) @Pattern(regexp="[A-Za-z0-9_.-]+") String username, @NotBlank @Size(max=100) String displayName, @NotNull UserRole role, @NotBlank String temporaryPassword) {}
