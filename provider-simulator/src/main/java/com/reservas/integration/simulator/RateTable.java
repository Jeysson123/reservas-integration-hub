package com.reservas.integration.simulator;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/** Looks up the rates each simulated API offers. */
@ApplicationScoped
public class RateTable {

  private static final int TOTAL_SCALE = 4;

  private final SimulatorConfig config;

  public RateTable(SimulatorConfig config) {
    this.config = config;
  }

  public Optional<BigDecimal> rate(String api, String from, String to) {
    return Optional.ofNullable(config.apis().get(api).rates().get(from + "-" + to));
  }

  public Optional<BigDecimal> total(String api, String from, String to, BigDecimal amount) {
    return rate(api, from, to)
        .map(rate -> rate.multiply(amount).setScale(TOTAL_SCALE, RoundingMode.HALF_EVEN));
  }
}
