package com.reservas.integration.offers.domain;

/** Why a provider made no offer. */
public record ProviderFailure(String provider, Reason reason) {

  /** Kinds of failure. */
  public enum Reason {
    TIMEOUT,
    UNAVAILABLE,
    INVALID_RESPONSE,
    UNSUPPORTED_PAIR
  }
}
