package com.reservas.integration.simulator;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;

/** API1: flat JSON in, the exchange rate out. */
@Path("/api1/rates")
@RolesAllowed("API1")
@RunOnVirtualThread
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class Api1Resource {

  private final RateTable rates;

  public Api1Resource(RateTable rates) {
    this.rates = rates;
  }

  @POST
  public RateResponse rate(@NotNull @Valid RateRequest request) {
    return rates
        .rate("api1", request.from(), request.to())
        .map(RateResponse::new)
        .orElseThrow(() -> new ClientErrorException("Unsupported currency pair", 422));
  }

  /** Request body. */
  public record RateRequest(
      @NotBlank String from, @NotBlank String to, @NotNull @Positive BigDecimal value) {}

  /** Response body. */
  public record RateResponse(BigDecimal rate) {}
}
