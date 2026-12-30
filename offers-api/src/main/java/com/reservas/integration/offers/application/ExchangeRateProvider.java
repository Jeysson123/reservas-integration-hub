package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.ConversionRequest;
import java.math.BigDecimal;

/** Output port: a source of offers. Implement it to add a provider. */
public interface ExchangeRateProvider {

  String name();

  /**
   * Asks for the converted amount.
   *
   * @throws ProviderException when the provider gives no usable answer
   */
  BigDecimal convert(ConversionRequest request);
}
