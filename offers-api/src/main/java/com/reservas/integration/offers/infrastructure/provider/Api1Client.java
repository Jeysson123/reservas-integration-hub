package com.reservas.integration.offers.infrastructure.provider;

import io.quarkus.rest.client.reactive.ClientBasicAuth;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** HTTP contract of API1. */
@Path("/rates")
@RegisterRestClient(configKey = "api1")
@ClientBasicAuth(username = "${providers.api1.username}", password = "${providers.api1.password}")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
interface Api1Client {

  @POST
  RateResponse rate(RateRequest request);

  record RateRequest(String from, String to, BigDecimal value) {}

  record RateResponse(BigDecimal rate) {}
}
