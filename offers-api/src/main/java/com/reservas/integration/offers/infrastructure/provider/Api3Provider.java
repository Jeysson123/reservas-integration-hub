package com.reservas.integration.offers.infrastructure.provider;

import com.reservas.integration.offers.application.ExchangeRateProvider;
import com.reservas.integration.offers.application.ProviderException;
import com.reservas.integration.offers.application.UnsupportedPairException;
import com.reservas.integration.offers.domain.ConversionRequest;
import com.reservas.integration.offers.domain.ProviderFailure.Reason;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.rest.client.inject.RestClient;

/** API3 wraps the total in an envelope whose status code can differ from the HTTP one. */
@ApplicationScoped
public class Api3Provider implements ExchangeRateProvider {

  private final Api3Client client;

  Api3Provider(@RestClient Api3Client client) {
    this.client = client;
  }

  @Override
  public String name() {
    return "API3";
  }

  @Override
  @CircuitBreaker(skipOn = UnsupportedPairException.class)
  public BigDecimal convert(ConversionRequest request) {
    var body =
        new Api3Client.ExchangeRequest(
            new Api3Client.Exchange(
                request.source().getCurrencyCode(),
                request.target().getCurrencyCode(),
                request.amount()));
    var envelope = ProviderCall.execute(() -> client.exchange(body));
    requireSuccess(envelope);
    BigDecimal total = envelope.data() == null ? null : envelope.data().total();
    return ProviderCall.requirePositive(total, "data.total");
  }

  private static void requireSuccess(Api3Client.Envelope envelope) {
    Integer status = envelope.statusCode();
    if (status == null) {
      throw new ProviderException(Reason.INVALID_RESPONSE, "Missing statusCode");
    }
    if (status == ProviderCall.UNPROCESSABLE) {
      throw new UnsupportedPairException("Currency pair not supported");
    }
    if (status != 200) {
      throw new ProviderException(Reason.UNAVAILABLE, "Envelope status " + status);
    }
  }
}
