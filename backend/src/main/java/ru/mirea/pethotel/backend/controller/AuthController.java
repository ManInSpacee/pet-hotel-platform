package ru.mirea.pethotel.backend.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.*;
import ru.mirea.pethotel.backend.service.AuthService;
import ru.mirea.pethotel.backend.service.UserAccountService;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AuthService authService;
    private final UserAccountService userAccountService;

    AuthController(AuthService authService, UserAccountService userAccountService) {
        this.authService = authService;
        this.userAccountService = userAccountService;
    }

    @SecurityRequirements
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest body, HttpServletResponse response) {
        AuthResult result = authService.login(body.username(), body.password());
        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", result.refreshToken().token())
                .httpOnly(true)
                .secure(false)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(Duration.between(Instant.now(), result.refreshToken().expiresAt()))
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return new LoginResponse(result.accessToken());
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        UserAccount user = userAccountService.findByUsername(authentication.getName());
        return new CurrentUserResponse(user.getId(), user.getUsername(), user.getRole(), user.isMustChangePassword());
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest body, HttpServletResponse response) {
        userAccountService.changePassword(authentication.getName(), body.oldPassword(), body.newPassword());
        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", "")
                .httpOnly(true)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements
    @PostMapping("/logout")
    public void logout(@CookieValue(name = "refresh_token", required = false) String rawToken, HttpServletResponse response) {
        authService.logout(rawToken);
        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", "")
                .httpOnly(true)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @SecurityRequirements
    @PostMapping("/refresh")
    public LoginResponse refresh(@CookieValue(name = "refresh_token", required = false) String rawToken, HttpServletResponse response) {
        AuthResult result = authService.refresh(rawToken);
        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", result.refreshToken().token())
                .httpOnly(true)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(Duration.between(Instant.now(), result.refreshToken().expiresAt()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return new LoginResponse(result.accessToken());
    }

    @SecurityRequirements
    @GetMapping("csrf")
    public CsrfToken csrf(CsrfToken csrfToken) {
        return csrfToken;
    }
}
