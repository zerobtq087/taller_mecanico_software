package com.taller.security.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {
    @Test
    void blocksTheAccountAfterFiveFailedAttemptsAndClearsAfterSuccess() {
        LoginAttemptService service = new LoginAttemptService();
        String email = "persona@ejemplo.com";

        for (int attempt = 0; attempt < 5; attempt++) {
            service.registerFailure(email);
        }

        assertThrows(TooManyLoginAttemptsException.class, () -> service.assertAllowed(email));
        service.clear(email);
        assertDoesNotThrow(() -> service.assertAllowed(email));
    }
}
