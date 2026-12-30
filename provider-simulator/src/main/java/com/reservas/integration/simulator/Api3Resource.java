package com.reservas.integration.simulator;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;

/** API3: nested JSON in, the total inside an envelope that carries its own status code. */
@Path("/api3/exchanges")
@RolesAllowed("API3")
@RunOnVirtualThread
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class Api3Resource {

  private final RateTable rates;

  public Api3Resource(RateTable rates) {
    this.rates = rates;
  }

  /** Answers HTTP 200 even for unsupported pairs: the outcome is in the envelope. */
  @POST
  public Envelope exchange(@NotNull @Valid ExchangeRequest request) {
    Exchange exchange = request.exchange();
    return rates
        .total("api3", exchange.sourceCurrency(), exchange.targetCurrency(), exchange.quantity())
        .map(total -> new Envelope(200, "OK", new Data(total)))
        .orElseGet(() -> new Envelope(422, "Unsupported currency pair", null));
  }

  /** Request body. */
  public record ExchangeRequest(@NotNull @Valid Exchange exchange) {}

  /** What to exchange. */
  public record Exchange(
      @NotBlank String sourceCurrency,
      @NotBlank String targetCurrency,
      @NotNull @Positive BigDecimal quantity) {}

  /** Response body. */
  public record Envelope(int statusCode, String message, Data data) {}

  /** Payload of a successful answer. */
  public record Data(BigDecimal total) {}
}
