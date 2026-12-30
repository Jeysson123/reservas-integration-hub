package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.ProviderFailure;
import java.util.List;

/** No provider made an offer. */
public class NoOffersException extends RuntimeException {

  private final transient List<ProviderFailure> failures;

  public NoOffersException(List<ProviderFailure> failures) {
    super("No provider returned a valid offer");
    this.failures = List.copyOf(failures);
  }

  public List<ProviderFailure> failures() {
    return failures;
  }

  /** True when every provider answered and none of them trades the pair. */
  public boolean unsupportedEverywhere() {
    return !failures.isEmpty()
        && failures.stream()
            .allMatch(failure -> failure.reason() == ProviderFailure.Reason.UNSUPPORTED_PAIR);
  }
}
