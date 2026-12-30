package com.reservas.integration.simulator;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class ProviderApisTest {

  @Test
  void api1ReturnsTheRate() {
    call("api1", "api1-client", "api1-demo", "USD", "DOP", "1000")
        .statusCode(200)
        .body("rate", equalTo(62.10f));
  }

  @Test
  void api2ReturnsTheConvertedAmountAsXml() {
    call("api2", "api2-client", "api2-demo", "USD", "DOP", "1000")
        .statusCode(200)
        .contentType(ContentType.XML)
        .body("XML.Result", equalTo("62350.0000"));
  }

  @Test
  void api3ReturnsTheTotalInsideTheEnvelope() {
    call("api3", "api3-client", "api3-demo", "USD", "DOP", "1000")
        .statusCode(200)
        .body("statusCode", equalTo(200))
        .body("data.total", equalTo(62250.0f));
  }

  @ParameterizedTest
  @ValueSource(strings = {"api1", "api2"})
  void unsupportedPairIsUnprocessable(String api) {
    call(api, api + "-client", api + "-demo", "USD", "JPY", "10").statusCode(422);
  }

  @Test
  void api3ReportsAnUnsupportedPairInTheEnvelope() {
    call("api3", "api3-client", "api3-demo", "USD", "JPY", "10")
        .statusCode(200)
        .body("statusCode", equalTo(422))
        .body("data", nullValue());
  }

  @ParameterizedTest
  @ValueSource(strings = {"api1", "api2", "api3"})
  void nonPositiveAmountIsRejected(String api) {
    call(api, api + "-client", api + "-demo", "USD", "DOP", "0").statusCode(400);
  }

  @ParameterizedTest
  @ValueSource(strings = {"api1", "api2", "api3"})
  void wrongPasswordIsUnauthorized(String api) {
    call(api, api + "-client", "wrong", "USD", "DOP", "10").statusCode(401);
  }

  @ParameterizedTest
  @CsvSource({
    "api1-client,api1-demo,200,403,403",
    "api2-client,api2-demo,403,200,403",
    "api3-client,api3-demo,403,403,200",
    "partner,partner-demo,200,403,200"
  })
  void eachUserReachesOnlyTheApisOfItsRoles(
      String user, String password, int api1, int api2, int api3) {
    call("api1", user, password, "USD", "DOP", "10").statusCode(api1);
    call("api2", user, password, "USD", "DOP", "10").statusCode(api2);
    call("api3", user, password, "USD", "DOP", "10").statusCode(api3);
  }

  @Test
  void externalEntitiesInXmlAreNotResolved() {
    given()
        .auth()
        .preemptive()
        .basic("api2-client", "api2-demo")
        .contentType(ContentType.XML)
        .accept(ContentType.XML)
        .body(
            "<!DOCTYPE XML [<!ENTITY pair SYSTEM \"data:,USD\">]>"
                + "<XML><From>&pair;</From><To>DOP</To><Amount>10</Amount></XML>")
        .post("/api2/conversions")
        .then()
        .statusCode(not(comparesEqualTo(200)))
        .body(not(containsString("Result")));
  }

  static ValidatableResponse call(
      String api, String user, String password, String from, String to, String amount) {
    var request = given().auth().preemptive().basic(user, password);
    return switch (api) {
      case "api1" ->
          request
              .contentType(ContentType.JSON)
              .accept(ContentType.JSON)
              .body("{\"from\":\"%s\",\"to\":\"%s\",\"value\":%s}".formatted(from, to, amount))
              .post("/api1/rates")
              .then();
      case "api2" ->
          request
              .contentType(ContentType.XML)
              .accept(ContentType.XML)
              .body(
                  "<XML><From>%s</From><To>%s</To><Amount>%s</Amount></XML>"
                      .formatted(from, to, amount))
              .post("/api2/conversions")
              .then();
      case "api3" ->
          request
              .contentType(ContentType.JSON)
              .accept(ContentType.JSON)
              .body(
                  "{\"exchange\":{\"sourceCurrency\":\"%s\",\"targetCurrency\":\"%s\",\"quantity\":%s}}"
                      .formatted(from, to, amount))
              .post("/api3/exchanges")
              .then();
      default -> throw new IllegalArgumentException(api);
    };
  }
}
