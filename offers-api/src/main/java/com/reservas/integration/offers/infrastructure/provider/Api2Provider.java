package com.reservas.integration.offers.infrastructure.provider;

import com.reservas.integration.offers.application.ExchangeRateProvider;
import com.reservas.integration.offers.application.UnsupportedPairException;
import com.reservas.integration.offers.domain.ConversionRequest;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.rest.client.inject.RestClient;

/** API2 speaks XML and returns the converted amount. */
@ApplicationScoped
public class Api2Provider implements ExchangeRateProvider {

  private final Api2Client client;

  Api2Provider(@RestClient Api2Client client) {
    this.client = client;
  }

  @Override
  public String name() {
    return "API2";
  }

  @Override
  @CircuitBreaker(skipOn = UnsupportedPairException.class)
  public BigDecimal convert(ConversionRequest request) {
    var body = new Api2Client.XmlRequest();
    body.from = request.source().getCurrencyCode();
    body.to = request.target().getCurrencyCode();
    body.amount = request.amount();
    var response = ProviderCall.execute(() -> client.convert(body));
    return ProviderCall.requirePositive(response.result, "Result");
  }
}
