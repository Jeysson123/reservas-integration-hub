package com.reservas.integration.offers.infrastructure;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToXml;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API1;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API2;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.API3;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.answer;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.json;
import static com.reservas.integration.offers.infrastructure.ProvidersMock.xml;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.BasicCredentials;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import com.reservas.integration.offers.application.ExchangeRateProvider;
import com.reservas.integration.offers.application.ProviderException;
import com.reservas.integration.offers.domain.ConversionRequest;
import com.reservas.integration.offers.domain.ProviderFailure.Reason;
import io.quarkus.arc.All;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

@QuarkusTest
@QuarkusTestResource(ProvidersMock.class)
class ProviderAdaptersTest {

  private static final ConversionRequest REQUEST =
      ConversionRequest.of("USD", "DOP", new BigDecimal("1000"));

  WireMockServer server;

  @Inject @All List<ExchangeRateProvider> providers;

  @BeforeEach
  void reset() {
    ProvidersMock.everyoneAnswers(server);
  }

  @ParameterizedTest
  @CsvSource({"API1,62100", "API2,62350", "API3,62250"})
  void readsTheConvertedAmount(String name, BigDecimal expected) {
    assertThat(provider(name).convert(REQUEST)).isEqualByComparingTo(expected);
  }

  @Test
  void sendsEachContractWithItsOwnCredentials() {
    providers.forEach(provider -> provider.convert(REQUEST));

    server.verify(
        postRequestedFor(urlEqualTo(API1))
            .withBasicAuth(new BasicCredentials("api1-client", "api1-demo"))
            .withRequestBody(equalToJson("{\"from\":\"USD\",\"to\":\"DOP\",\"value\":1000}")));
    server.verify(
        postRequestedFor(urlEqualTo(API2))
            .withBasicAuth(new BasicCredentials("api2-client", "api2-demo"))
            .withRequestBody(
                equalToXml("<XML><From>USD</From><To>DOP</To><Amount>1000</Amount></XML>")));
    server.verify(
        postRequestedFor(urlEqualTo(API3))
            .withBasicAuth(new BasicCredentials("api3-client", "api3-demo"))
            .withRequestBody(
                equalToJson(
                    "{\"exchange\":{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"DOP\","
                        + "\"quantity\":1000}}")));
  }

  static Stream<Arguments> badAnswers() {
    return Stream.of(
        Arguments.of("API1", API1, json("{\"rate\":0}"), Reason.INVALID_RESPONSE),
        Arguments.of("API1", API1, json("{}"), Reason.INVALID_RESPONSE),
        Arguments.of("API1", API1, json("not json"), Reason.INVALID_RESPONSE),
        Arguments.of("API1", API1, json("{\"rate\":\"abc\"}"), Reason.INVALID_RESPONSE),
        Arguments.of("API1", API1, aResponse().withStatus(204), Reason.INVALID_RESPONSE),
        Arguments.of("API1", API1, aResponse().withStatus(500), Reason.UNAVAILABLE),
        Arguments.of("API1", API1, aResponse().withStatus(401), Reason.UNAVAILABLE),
        Arguments.of("API1", API1, aResponse().withStatus(422), Reason.UNSUPPORTED_PAIR),
        Arguments.of("API1", API1, json("{\"rate\":1}").withFixedDelay(3500), Reason.TIMEOUT),
        Arguments.of(
            "API1",
            API1,
            aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER),
            Reason.UNAVAILABLE),
        Arguments.of("API2", API2, xml("<XML/>"), Reason.INVALID_RESPONSE),
        Arguments.of("API2", API2, xml("not xml"), Reason.INVALID_RESPONSE),
        Arguments.of("API2", API2, xml("<XML><Result>abc</Result></XML>"), Reason.INVALID_RESPONSE),
        Arguments.of("API2", API2, xml("<XML><Result>-5</Result></XML>"), Reason.INVALID_RESPONSE),
        Arguments.of("API3", API3, json("{}"), Reason.INVALID_RESPONSE),
        Arguments.of("API3", API3, json("{\"statusCode\":200}"), Reason.INVALID_RESPONSE),
        Arguments.of("API3", API3, json("{\"statusCode\":500}"), Reason.UNAVAILABLE),
        Arguments.of("API3", API3, json("{\"statusCode\":422}"), Reason.UNSUPPORTED_PAIR));
  }

  @ParameterizedTest
  @MethodSource("badAnswers")
  void classifiesBadAnswers(
      String name, String path, ResponseDefinitionBuilder response, Reason reason) {
    answer(server, path, response);

    assertThatExceptionOfType(ProviderException.class)
        .isThrownBy(() -> provider(name).convert(REQUEST))
        .satisfies(e -> assertThat(e.reason()).isEqualTo(reason));
  }

  private ExchangeRateProvider provider(String name) {
    return providers.stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
  }
}
