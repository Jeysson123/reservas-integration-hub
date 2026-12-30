package com.reservas.integration.offers.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/** What the client wants to convert. */
public record ConversionRequest(Currency source, Currency target, BigDecimal amount) {

  public ConversionRequest {
    Objects.requireNonNull(source, "source");
    Objects.requireNonNull(target, "target");
    Objects.requireNonNull(amount, "amount");
    if (source.equals(target)) {
      throw new InvalidConversionException("Source and target currencies must be different");
    }
    if (amount.signum() <= 0) {
      throw new InvalidConversionException("Amount must be greater than zero");
    }
  }

  /** Creates a request from ISO 4217 codes. */
  public static ConversionRequest of(String source, String target, BigDecimal amount) {
    return new ConversionRequest(currency(source), currency(target), amount);
  }

  private static Currency currency(String code) {
    try {
      return Currency.getInstance(code);
    } catch (IllegalArgumentException e) {
      throw new InvalidConversionException("Unknown currency code: " + code);
    }
  }
}
