package com.reservas.integration.offers.infrastructure;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API1;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API2;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API3;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.answer;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.json;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.xml;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
@QuarkusTestResource(ProvidersMock.class)
class BestDealApiTest {

  private static final String VALID =
      "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\",\"amount\":1000}";

  WireMockServer server;

  @BeforeEach
  void reset() {
    ProvidersMock.everyoneAnswers(server);
  }

  @Test
  void returnsTheHighestOffer() {
    best(VALID)
        .statusCode(200)
        .body("bestOffer.provider", equalTo("API2"))
        .body("bestOffer.convertedAmount", equalTo(62350.00f))
        .body("offers.provider", equalTo(java.util.List.of("API2", "API3", "API1")))
        .body("failedProviders", hasSize(0));
  }

  @Test
  void stillAnswersWhenSomeProvidersFail() {
    answer(server, API2, xml("garbage"));
    answer(server, API3, aResponse().withStatus(500));

    best(VALID)
        .statusCode(200)
        .body("bestOffer.provider", equalTo("API1"))
        .body("failedProviders.provider", hasItems("API2", "API3"))
        .body("failedProviders.reason", hasItems("INVALID_RESPONSE", "UNAVAILABLE"));
  }

  @Test
  void isUnavailableWhenEveryProviderFails() {
    for (String api : new String[] {API1, API2, API3}) {
      answer(server, api, aResponse().withStatus(503));
    }

    best(VALID).statusCode(503).contentType("application/problem+json").body("errors", hasSize(3));
  }

  @Test
  void isUnprocessableWhenNobodyTradesThePair() {
    answer(server, API1, aResponse().withStatus(422));
    answer(server, API2, aResponse().withStatus(422));
    answer(server, API3, json("{\"statusCode\":422,\"message\":\"no\"}"));

    best(VALID).statusCode(422);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "not json",
        "{}",
        "{\"sourceCurrency\":\"usd\",\"targetCurrency\":\"DOP\",\"amount\":1}",
        "{\"sourceCurrency\":\"ZZZ\",\"targetCurrency\":\"DOP\",\"amount\":1}",
        "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"USD\",\"amount\":1}",
        "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\",\"amount\":0}",
        "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\",\"amount\":\"abc\"}",
        "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\",\"amount\":1.234}"
      })
  void rejectsInvalidInput(String body) {
    best(body).statusCode(400).contentType("application/problem+json");
  }

  @Test
  void requiresAToken() {
    given()
        .contentType(ContentType.JSON)
        .body(VALID)
        .post("/api/v1/offers/best")
        .then()
        .statusCode(401);
    best(VALID, "not.a.token").statusCode(401);
  }

  @Test
  void requiresTheRole() {
    best(VALID, token("guest", "guest-demo")).statusCode(403);
  }

  @ParameterizedTest
  @ValueSource(strings = {"teller", "nobody"})
  void rejectsWrongCredentials(String user) {
    login(user, "wrong").statusCode(401).contentType("application/problem+json");
  }

  @Test
  void returnsTheCorrelationIdUnlessItIsUnsafe() {
    var request = given().contentType(ContentType.JSON).body(VALID);
    request
        .auth()
        .oauth2(token("teller", "teller-demo"))
        .header("X-Correlation-Id", "abc-123")
        .post("/api/v1/offers/best")
        .then()
        .header("X-Correlation-Id", "abc-123");
    given()
        .auth()
        .oauth2(token("teller", "teller-demo"))
        .contentType(ContentType.JSON)
        .body(VALID)
        .header("X-Correlation-Id", "forged line")
        .post("/api/v1/offers/best")
        .then()
        .header("X-Correlation-Id", not(equalTo("forged line")))
        .header("X-Correlation-Id", matchesPattern("[0-9a-f-]{36}"));
  }

  static ValidatableResponse best(String body) {
    return best(body, token("teller", "teller-demo"));
  }

  static ValidatableResponse best(String body, String token) {
    return given()
        .auth()
        .oauth2(token)
        .contentType(ContentType.JSON)
        .body(body)
        .post("/api/v1/offers/best")
        .then();
  }

  static String token(String user, String password) {
    return login(user, password).statusCode(200).extract().path("access_token");
  }

  private static ValidatableResponse login(String user, String password) {
    return given()
        .contentType(ContentType.JSON)
        .body("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(user, password))
        .post("/api/v1/auth/token")
        .then();
  }
}
