package com.reservas.integration.offers.infrastructure;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.util.Map;

/** One HTTP server that plays the three providers. */
public class ProvidersMock implements QuarkusTestResourceLifecycleManager {

  static final String API1 = "/api1/rates";
  static final String API2 = "/api2/conversions";
  static final String API3 = "/api3/exchanges";

  private WireMockServer server;

  @Override
  public Map<String, String> start() {
    server = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    server.start();
    return Map.of(
        "quarkus.rest-client.api1.url", server.baseUrl() + "/api1",
        "quarkus.rest-client.api2.url", server.baseUrl() + "/api2",
        "quarkus.rest-client.api3.url", server.baseUrl() + "/api3");
  }

  @Override
  public void inject(TestInjector injector) {
    injector.injectIntoFields(server, new TestInjector.MatchesType(WireMockServer.class));
  }

  @Override
  public void stop() {
    if (server != null) {
      server.stop();
    }
  }

  /** 1000 units convert to 62100 (API1), 62350 (API2) and 62250 (API3). */
  static void everyoneAnswers(WireMockServer server) {
    server.resetAll();
    answer(server, API1, json("{\"rate\":62.10}"));
    answer(server, API2, xml("<XML><Result>62350.00</Result></XML>"));
    answer(
        server, API3, json("{\"statusCode\":200,\"message\":\"OK\",\"data\":{\"total\":62250}}"));
  }

  static void answer(WireMockServer server, String path, ResponseDefinitionBuilder response) {
    server.stubFor(post(path).willReturn(response));
  }

  static ResponseDefinitionBuilder json(String body) {
    return aResponse().withHeader("Content-Type", "application/json").withBody(body);
  }

  static ResponseDefinitionBuilder xml(String body) {
    return aResponse().withHeader("Content-Type", "application/xml").withBody(body);
  }
}
