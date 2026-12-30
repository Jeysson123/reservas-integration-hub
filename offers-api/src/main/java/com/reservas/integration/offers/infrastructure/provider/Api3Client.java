package com.reservas.integration.offers.infrastructure.provider;

import io.quarkus.rest.client.reactive.ClientBasicAuth;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** HTTP contract of API3. */
@Path("/exchanges")
@RegisterRestClient(configKey = "api3")
@ClientBasicAuth(username = "${providers.api3.username}", password = "${providers.api3.password}")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
interface Api3Client {

  @POST
  Envelope exchange(ExchangeRequest request);

  record ExchangeRequest(Exchange exchange) {}

  record Exchange(String sourceCurrency, String targetCurrency, BigDecimal quantity) {}

  record Envelope(Integer statusCode, String message, Data data) {}

  record Data(BigDecimal total) {}
}
