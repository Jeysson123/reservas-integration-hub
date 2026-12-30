package com.reservas.integration.offers.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.Currency;

/** Amount a provider would deliver, in the minor unit of the target currency. */
public record Offer(String provider, BigDecimal convertedAmount) {

  /** Highest amount first; equal amounts are ordered by name so the result is repeatable. */
  public static final Comparator<Offer> BEST_FIRST =
      Comparator.comparing(Offer::convertedAmount).reversed().thenComparing(Offer::provider);

  /** Rounds the amount to what the client can actually receive. */
  public static Offer of(String provider, BigDecimal amount, Currency target) {
    int decimals = Math.max(target.getDefaultFractionDigits(), 0);
    return new Offer(provider, amount.setScale(decimals, RoundingMode.HALF_EVEN));
  }
}
