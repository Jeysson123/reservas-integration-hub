package com.reservas.integration.offers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OfferTest {

  @ParameterizedTest
  @CsvSource({"DOP,10.126,10.13", "JPY,10.6,11", "KWD,1.23456,1.235"})
  void roundsToTheMinorUnitOfTheTargetCurrency(String currency, BigDecimal amount, String result) {
    Offer offer = Offer.of("A", amount, Currency.getInstance(currency));

    assertThat(offer.convertedAmount()).isEqualTo(new BigDecimal(result));
  }

  @Test
  void ordersByAmountAndThenByName() {
    Offer low = new Offer("A", new BigDecimal("1.00"));
    Offer highB = new Offer("B", new BigDecimal("2.00"));
    Offer highC = new Offer("C", new BigDecimal("2.00"));

    assertThat(Stream.of(low, highC, highB).sorted(Offer.BEST_FIRST))
        .containsExactly(highB, highC, low);
  }
}
