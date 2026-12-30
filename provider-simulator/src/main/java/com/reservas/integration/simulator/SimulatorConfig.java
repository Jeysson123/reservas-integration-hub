package com.reservas.integration.simulator;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/** Settings of the simulated providers. */
@ConfigMapping(prefix = "simulator")
public interface SimulatorConfig {

  /** APIs this instance answers for. The others return 404, so one image can act as one API. */
  Set<String> served();

  /** How long a request waits when the fault is {@link Fault#SLOW}. */
  @WithDefault("5s")
  Duration slowDelay();

  /** Settings by API name: api1, api2, api3. */
  Map<String, Api> apis();

  /** Settings of one API. */
  interface Api {
    @WithDefault("NONE")
    Fault fault();

    /** Exchange rates by pair, for example USD-DOP. */
    Map<String, BigDecimal> rates();
  }

  /** Failure the API pretends to have. */
  enum Fault {
    NONE,
    ERROR,
    INVALID,
    SLOW
  }
}
