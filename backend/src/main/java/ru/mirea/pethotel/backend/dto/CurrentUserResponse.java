package ru.mirea.pethotel.backend.dto;

import ru.mirea.pethotel.backend.domain.enums.UserRole;

import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String username,
        UserRole role,
        boolean mustChangePassword
) {
}
