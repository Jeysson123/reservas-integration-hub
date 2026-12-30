package com.reservas.integration.offers.domain;

/** The requested conversion makes no sense, whatever the providers answer. */
public class InvalidConversionException extends RuntimeException {

  public InvalidConversionException(String message) {
    super(message);
  }
}
