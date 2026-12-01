package ru.mirea.pethotel.backend.security;


import org.springframework.stereotype.Component;
import ru.mirea.pethotel.backend.error.BusinessRuleException;

import java.nio.charset.StandardCharsets;

@Component
public class PasswordPolicy {
    public void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 12) {
            throw new BusinessRuleException("Длина пароля должна быть не менее 12 символов");
        }

        boolean hasUpperCase = rawPassword.codePoints().anyMatch(Character::isUpperCase);
        boolean hasLowerCase = rawPassword.codePoints().anyMatch(Character::isLowerCase);
        boolean hasDigit = rawPassword.codePoints().anyMatch(Character::isDigit);
        boolean hasSpecial = rawPassword.codePoints().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c) && !Character.isSpaceChar(c));
        boolean exceedsBCryptLength = rawPassword.getBytes(StandardCharsets.UTF_8).length > 72;

        if (!hasUpperCase || !hasLowerCase || !hasDigit || !hasSpecial) {
            throw new BusinessRuleException("Пароль должен содержать хотя бы одну заглавную букву, одну строчную букву и одну цифру, и не должен содержать пробелы");
        }
        if (exceedsBCryptLength) {
            throw new BusinessRuleException("Пароль не должен превышать 72 байта в UTF-8");
        }
    }
}
