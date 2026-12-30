package com.reservas.integration.offers.infrastructure.provider;

import com.reservas.integration.offers.application.ExchangeRateProvider;
import com.reservas.integration.offers.application.UnsupportedPairException;
import com.reservas.integration.offers.domain.ConversionRequest;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.rest.client.inject.RestClient;

/** API1 returns a rate, so the converted amount is calculated here. */
@ApplicationScoped
public class Api1Provider implements ExchangeRateProvider {

  private final Api1Client client;

  Api1Provider(@RestClient Api1Client client) {
    this.client = client;
  }

  @Override
  public String name() {
    return "API1";
  }

  @Override
  @CircuitBreaker(skipOn = UnsupportedPairException.class)
  public BigDecimal convert(ConversionRequest request) {
    var body =
        new Api1Client.RateRequest(
            request.source().getCurrencyCode(),
            request.target().getCurrencyCode(),
            request.amount());
    var response = ProviderCall.execute(() -> client.rate(body));
    return ProviderCall.requirePositive(response.rate(), "rate").multiply(request.amount());
  }
}
