package ru.mirea.pethotel.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mirea.pethotel.backend.error.ErrorResponse;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    private final JsonMapper jsonMapper;

    public PasswordChangeRequiredFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !((authentication.getPrincipal()) instanceof AccountUserDetails user)) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!user.isMustChangePassword()) {
            filterChain.doFilter(request, response);
            return;
        }
        String path = request.getServletPath();
        String method = request.getMethod();
        boolean allowed = ("GET".equals(method) && "/api/auth/me".equals(path)
                || "POST".equals(method) && "/api/auth/login".equals(path)
                || "POST".equals(method) && "/api/auth/change-password".equals(path)
                || "GET".equals(method) && "/api/auth/csrf".equals(path)
                || "POST".equals(method) && "/api/auth/refresh".equals(path)
                || "POST".equals(method) && "/api/auth/logout".equals(path));
        if (allowed) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ErrorResponse error = ErrorResponse.of(HttpServletResponse.SC_FORBIDDEN, "необходимо сменить временный пароль");
        jsonMapper.writeValue(response.getWriter(), error);

    }
}
