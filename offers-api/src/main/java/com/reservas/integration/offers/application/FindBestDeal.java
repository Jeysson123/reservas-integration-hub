package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.BestDeal;
import com.reservas.integration.offers.domain.ConversionRequest;

/** Input port: compares the offers of every provider. */
public interface FindBestDeal {

  /**
   * Returns the offer with the highest converted amount.
   *
   * @throws NoOffersException when no provider made an offer
   */
  BestDeal find(ConversionRequest request);
}
