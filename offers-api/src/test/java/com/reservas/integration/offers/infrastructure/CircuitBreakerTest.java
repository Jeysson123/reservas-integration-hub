package com.reservas.integration.offers.infrastructure;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.hamcrest.Matchers.equalTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestProfile(CircuitBreakerTest.Enabled.class)
@QuarkusTestResource(ProvidersMock.class)
class CircuitBreakerTest {

  private static final int CALLS_BEFORE_OPENING = 4;

  WireMockServer server;

  @Test
  void stopsCallingAProviderThatKeepsFailing() {
    ProvidersMock.everyoneAnswers(server);
    ProvidersMock.answer(server, ProvidersMock.API2, aResponse().withStatus(500));

    for (int i = 0; i < CALLS_BEFORE_OPENING + 3; i++) {
      BestDealApiTest.best(
              "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\",\"amount\":1000}")
          .statusCode(200)
          .body("bestOffer.provider", equalTo("API3"))
          .body("failedProviders[0].reason", equalTo("UNAVAILABLE"));
    }

    server.verify(CALLS_BEFORE_OPENING, postRequestedFor(urlEqualTo(ProvidersMock.API2)));
  }

  public static class Enabled implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
      return Map.of("MP_Fault_Tolerance_NonFallback_Enabled", "true");
    }
  }
}
