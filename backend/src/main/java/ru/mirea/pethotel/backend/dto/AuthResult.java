package ru.mirea.pethotel.backend.dto;

public record AuthResult(String accessToken, IssuedRefreshToken refreshToken) {
}
