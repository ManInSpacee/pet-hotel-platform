package ru.mirea.pethotel.backend.security;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class JwtTest {

    @Autowired
    JwtService service;

    @Test
    void shouldReadSubjectFromSignedToken() {
        String token = service.generateToken("admin");
        String username = service.extractUsername(token);
        assertEquals("admin", username);
    }
}
