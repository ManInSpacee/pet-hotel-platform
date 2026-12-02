package ru.mirea.pethotel.backend.dto;
import java.util.UUID;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
public record AdminUserResponse(UUID id, String username, String displayName,
        UserRole role, boolean enabled, boolean mustChangePassword) {
    public static AdminUserResponse from(UserAccount user) {
        return new AdminUserResponse(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getRole(), user.isEnabled(), user.isMustChangePassword());
    }
}
