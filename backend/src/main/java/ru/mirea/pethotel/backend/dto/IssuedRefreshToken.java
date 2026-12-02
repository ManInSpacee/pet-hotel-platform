package ru.mirea.pethotel.backend.dto;

import java.time.Instant;

public record IssuedRefreshToken(String token, Instant expiresAt) {
}
