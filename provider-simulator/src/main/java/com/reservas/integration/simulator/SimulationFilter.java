package com.reservas.integration.simulator;

import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.time.Duration;
import org.jboss.logging.Logger;

/** Hides the APIs this instance does not serve and applies the configured fault. */
@Provider
public class SimulationFilter implements ContainerRequestFilter {

  private static final Logger LOG = Logger.getLogger(SimulationFilter.class);

  private final Instance<SimulatorConfig> configuration;

  /** Filters are created before the configuration is ready, so it is looked up on use. */
  public SimulationFilter(Instance<SimulatorConfig> configuration) {
    this.configuration = configuration;
  }

  @Override
  public void filter(ContainerRequestContext context) {
    SimulatorConfig config = configuration.get();
    String api = context.getUriInfo().getPathSegments().getFirst().getPath();
    SimulatorConfig.Api settings = config.apis().get(api);
    if (settings == null) {
      return;
    }
    if (!config.served().contains(api)) {
      context.abortWith(Response.status(Response.Status.NOT_FOUND).build());
      return;
    }
    if (settings.fault() != SimulatorConfig.Fault.NONE) {
      LOG.warnf("Simulating fault %s on %s", settings.fault(), api);
    }
    switch (settings.fault()) {
      case NONE -> {}
      case ERROR -> context.abortWith(Response.serverError().build());
      case INVALID ->
          context.abortWith(
              Response.ok("this is not a valid payload")
                  .type(context.getAcceptableMediaTypes().getFirst())
                  .build());
      case SLOW -> pause(config.slowDelay());
    }
  }

  private static void pause(Duration delay) {
    try {
      Thread.sleep(delay);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
