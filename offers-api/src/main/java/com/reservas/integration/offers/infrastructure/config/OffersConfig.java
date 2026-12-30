package com.reservas.integration.offers.infrastructure.config;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

/** Settings of the comparison. */
@ConfigMapping(prefix = "offers")
public interface OffersConfig {

  /** Longest time a comparison waits for the providers. */
  Duration deadline();
}
