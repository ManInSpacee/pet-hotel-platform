package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateOwnerRequest(
        @NotBlank(message = "Укажите логин владельца")
        @Pattern(regexp = "\\p{L}{1,12}", message = "В логине должны быть только буквы, до 12 символов")
        String login,
        @NotBlank(message = "Укажите имя и фамилию")
        @Size(max = 50, message = "Имя, фамилия и отчество должны занимать до 50 символов")
        String fullName,
        @NotBlank(message = "Укажите телефон")
        @Size(max = 40, message = "Укажите телефон, например 8 999 123-45-67")
        String phone
) {
}
