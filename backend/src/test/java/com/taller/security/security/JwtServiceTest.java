package com.taller.security.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.taller.security.model.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = "clave-de-prueba-de-32-caracteres-minimo-2026";

    @Test
    void generatesEncryptedCompactJweAndReadsItsClaims() {
        User user = new User();
        user.setEmail("cliente@ejemplo.com");
        user.incrementSessionVersion();
        JwtService service = new JwtService(SECRET, 15);

        String token = service.generate(user);

        assertEquals(5, token.split("\\.", -1).length, "JWE usa cinco segmentos compactos");
        assertEquals("cliente@ejemplo.com", service.subject(token));
        assertEquals(1L, service.sessionVersion(token));
    }

    @Test
    void rejectsEncryptedSessionWithAnotherKey() {
        User user = new User();
        user.setEmail("cliente@ejemplo.com");
        String token = new JwtService(SECRET, 15).generate(user);

        assertThrows(JwtException.class,
                () -> new JwtService("otra-clave-de-prueba-de-32-caracteres-2026", 15).claims(token));
    }

    @Test
    void requiresASecretLongEnoughForSessionEncryption() {
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> new JwtService("secreto-corto", 15));

        assertTrue(exception.getMessage().contains("32"));
    }

    @Test
    void rejectsAPlaceholderInsteadOfARealSecret() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("replace-with-a-random-secret-of-at-least-32-bytes", 15));
    }
}
