package ru.mirea.pethotel.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOwnerRequest(@NotBlank @Pattern(regexp = "\\p{L}{1,12}")  String login,
                                 @NotBlank @Size(min=10, max = 50) @Pattern(regexp = "\\p{L}+(?: \\p{L}+)*") String fullName,
                                 @NotBlank @Pattern(regexp = "\\+?[0-9]{11,20}") String phone) {
}
