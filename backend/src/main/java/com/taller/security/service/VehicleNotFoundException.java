package com.taller.security.service;

/** Señala que no existe un vehículo para el identificador solicitado. */
public class VehicleNotFoundException extends RuntimeException {
    public VehicleNotFoundException(String message) {
        super(message);
    }
}
