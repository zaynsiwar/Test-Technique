package com.example.flight.exception;

public class PlacesInsuffisantesException extends RuntimeException {
  public PlacesInsuffisantesException(String message) {
    super(message);
  }
}