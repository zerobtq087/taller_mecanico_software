package com.taller.security.service;

/** Excepción pública sin datos de cuenta para responder a intentos de fuerza bruta. */
public class TooManyLoginAttemptsException extends RuntimeException {
    public TooManyLoginAttemptsException() {
        super("Demasiados intentos de inicio de sesión. Intenta nuevamente en 15 minutos.");
    }
}
