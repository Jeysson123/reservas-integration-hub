package com.reservas.integration.offers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConversionRequestTest {

  @Test
  void acceptsAValidConversion() {
    var request = ConversionRequest.of("USD", "DOP", BigDecimal.TEN);

    assertThat(request.source().getCurrencyCode()).isEqualTo("USD");
    assertThat(request.target().getCurrencyCode()).isEqualTo("DOP");
  }

  @ParameterizedTest
  @CsvSource({
    "USD,USD,10,must be different",
    "ZZZ,DOP,10,Unknown currency code: ZZZ",
    "USD,DOP,0,greater than zero",
    "USD,DOP,-1,greater than zero"
  })
  void rejectsAMeaninglessConversion(
      String source, String target, BigDecimal amount, String message) {
    assertThatThrownBy(() -> ConversionRequest.of(source, target, amount))
        .isInstanceOf(InvalidConversionException.class)
        .hasMessageContaining(message);
  }
}
