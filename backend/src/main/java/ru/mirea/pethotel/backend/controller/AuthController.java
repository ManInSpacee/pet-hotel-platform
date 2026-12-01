package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.ChangePasswordRequest;
import ru.mirea.pethotel.backend.dto.CurrentUserResponse;
import ru.mirea.pethotel.backend.dto.LoginRequest;
import ru.mirea.pethotel.backend.dto.LoginResponse;
import ru.mirea.pethotel.backend.security.JwtService;
import ru.mirea.pethotel.backend.service.AuthService;
import ru.mirea.pethotel.backend.service.UserAccountService;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AuthService authService;
    private final JwtService jwtService;
    private final UserAccountService userAccountService;

    AuthController(AuthService authService, JwtService jwtService, UserAccountService userAccountService) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.userAccountService = userAccountService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest body) {
        Authentication authentication = authService.login(body.username(), body.password());
        String token = jwtService.generateToken(authentication.getName());
        return new LoginResponse(token);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        UserAccount user = userAccountService.findByUsername(authentication.getName());
        return new CurrentUserResponse(user.getId(), user.getUsername(), user.getRole(), user.isMustChangePassword());
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest body) {
        userAccountService.changePassword(authentication.getName(), body.oldPassword(), body.newPassword());
    }

}
