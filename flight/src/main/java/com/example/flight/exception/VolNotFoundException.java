package com.example.flight.exception;

public class VolNotFoundException extends RuntimeException {
    public VolNotFoundException(String message) {
        super(message);
    }
}