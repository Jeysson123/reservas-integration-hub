package com.reservas.integration.offers.domain;

import java.util.List;

/** The winning offer, every offer received (best first) and the providers that failed. */
public record BestDeal(Offer best, List<Offer> offers, List<ProviderFailure> failures) {

  public BestDeal {
    offers = List.copyOf(offers);
    failures = List.copyOf(failures);
  }
}
