package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.ProviderFailure;

/** The provider is healthy but does not trade this pair, so it must not trip a circuit breaker. */
public class UnsupportedPairException extends ProviderException {

  public UnsupportedPairException(String message) {
    super(ProviderFailure.Reason.UNSUPPORTED_PAIR, message);
  }
}
