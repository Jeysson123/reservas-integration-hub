package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.ProviderFailure;

/** A provider gave no usable answer. */
public class ProviderException extends RuntimeException {

  private final ProviderFailure.Reason reason;

  public ProviderException(ProviderFailure.Reason reason, String message, Throwable cause) {
    super(message, cause);
    this.reason = reason;
  }

  public ProviderException(ProviderFailure.Reason reason, String message) {
    this(reason, message, null);
  }

  public ProviderFailure.Reason reason() {
    return reason;
  }
}
