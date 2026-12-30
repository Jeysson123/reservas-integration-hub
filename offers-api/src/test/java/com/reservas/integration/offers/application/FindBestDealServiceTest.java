package com.reservas.integration.offers.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.reservas.integration.offers.domain.ConversionRequest;
import com.reservas.integration.offers.domain.Offer;
import com.reservas.integration.offers.domain.ProviderFailure;
import com.reservas.integration.offers.domain.ProviderFailure.Reason;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FindBestDealServiceTest {

  private static final ConversionRequest REQUEST =
      ConversionRequest.of("USD", "DOP", new BigDecimal("100"));
  private static final Duration GENEROUS = Duration.ofSeconds(10);

  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  @AfterEach
  void stop() {
    executor.shutdownNow();
  }

  @Test
  void picksTheHighestAmount() {
    var deal = find(GENEROUS, offering("A", "6200"), offering("B", "6235"), offering("C", "6210"));

    assertThat(deal.best()).isEqualTo(new Offer("B", new BigDecimal("6235.00")));
    assertThat(deal.offers()).extracting(Offer::provider).containsExactly("B", "C", "A");
    assertThat(deal.failures()).isEmpty();
  }

  @Test
  void ignoresProvidersThatFail() {
    var deal =
        find(
            GENEROUS,
            offering("A", "6200"),
            failing("B", new ProviderException(Reason.INVALID_RESPONSE, "garbage")),
            failing("C", new IllegalStateException("bug")));

    assertThat(deal.best().provider()).isEqualTo("A");
    assertThat(deal.failures())
        .containsExactly(
            new ProviderFailure("B", Reason.INVALID_RESPONSE),
            new ProviderFailure("C", Reason.UNAVAILABLE));
  }

  @Test
  void doesNotWaitPastTheDeadline() {
    var never = new CountDownLatch(1);
    var deal =
        find(
            Duration.ofMillis(500),
            offering("FAST", "6200"),
            provider("STUCK", () -> await(never)));

    assertThat(deal.best().provider()).isEqualTo("FAST");
    assertThat(deal.failures()).containsExactly(new ProviderFailure("STUCK", Reason.TIMEOUT));
  }

  /** Each provider answers only after both have been called: calling in sequence would time out. */
  @Test
  void asksEveryProviderAtTheSameTime() {
    var bothCalled = new CountDownLatch(2);
    Supplier<BigDecimal> waitsForTheOther =
        () -> {
          bothCalled.countDown();
          return await(bothCalled);
        };

    var deal = find(GENEROUS, provider("A", waitsForTheOther), provider("B", waitsForTheOther));

    assertThat(deal.offers()).hasSize(2);
  }

  @Test
  void failsWhenNobodyMakesAnOffer() {
    var down = failing("A", new ProviderException(Reason.UNAVAILABLE, "down"));
    var unsupported = failing("B", new UnsupportedPairException("no"));

    assertThatExceptionOfType(NoOffersException.class)
        .isThrownBy(() -> find(GENEROUS, down, unsupported))
        .satisfies(e -> assertThat(e.failures()).hasSize(2))
        .satisfies(e -> assertThat(e.unsupportedEverywhere()).isFalse());
    assertThatExceptionOfType(NoOffersException.class)
        .isThrownBy(() -> find(GENEROUS, unsupported))
        .satisfies(e -> assertThat(e.unsupportedEverywhere()).isTrue());
  }

  private com.reservas.integration.offers.domain.BestDeal find(
      Duration deadline, ExchangeRateProvider... providers) {
    return new FindBestDealService(List.of(providers), executor, deadline).find(REQUEST);
  }

  private static BigDecimal await(CountDownLatch latch) {
    try {
      if (!latch.await(8, TimeUnit.SECONDS)) {
        throw new IllegalStateException("Nobody opened the latch");
      }
      return BigDecimal.ONE;
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  private static ExchangeRateProvider offering(String name, String amount) {
    return provider(name, () -> new BigDecimal(amount));
  }

  private static ExchangeRateProvider failing(String name, RuntimeException failure) {
    return provider(
        name,
        () -> {
          throw failure;
        });
  }

  private static ExchangeRateProvider provider(String name, Supplier<BigDecimal> answer) {
    return new ExchangeRateProvider() {
      @Override
      public String name() {
        return name;
      }

      @Override
      public BigDecimal convert(ConversionRequest request) {
        return answer.get();
      }
    };
  }
}
