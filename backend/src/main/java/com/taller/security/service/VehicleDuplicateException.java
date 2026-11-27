package com.taller.security.service;

public class VehicleDuplicateException extends RuntimeException {
    public VehicleDuplicateException(String message) {
        super(message);
    }
}
