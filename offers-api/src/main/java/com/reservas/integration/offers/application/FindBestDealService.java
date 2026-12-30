package com.reservas.integration.offers.application;

import com.reservas.integration.offers.domain.BestDeal;
import com.reservas.integration.offers.domain.ConversionRequest;
import com.reservas.integration.offers.domain.Offer;
import com.reservas.integration.offers.domain.ProviderFailure;
import com.reservas.integration.offers.domain.ProviderFailure.Reason;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.jboss.logging.Logger;

/**
 * Asks every provider at the same time and keeps the best answer.
 *
 * <p>The highest amount is only known once everybody has answered, so the call lasts as long as the
 * slowest provider, and never longer than the deadline.
 */
public class FindBestDealService implements FindBestDeal {

  private static final Logger LOG = Logger.getLogger(FindBestDealService.class);

  private final List<ExchangeRateProvider> providers;
  private final ExecutorService executor;
  private final Duration deadline;

  public FindBestDealService(
      List<ExchangeRateProvider> providers, ExecutorService executor, Duration deadline) {
    this.providers = List.copyOf(providers);
    this.executor = executor;
    this.deadline = deadline;
  }

  @Override
  public BestDeal find(ConversionRequest request) {
    List<Future<Offer>> answers = askAll(request);
    List<Offer> offers = new ArrayList<>();
    List<ProviderFailure> failures = new ArrayList<>();
    for (int i = 0; i < answers.size(); i++) {
      collect(providers.get(i).name(), answers.get(i), offers, failures);
    }
    if (offers.isEmpty()) {
      throw new NoOffersException(failures);
    }
    offers.sort(Offer.BEST_FIRST);
    Offer best = offers.getFirst();
    LOG.infof(
        "Best deal %s -> %s: %s (%d offers, %d failures)",
        request.source(), request.target(), best.provider(), offers.size(), failures.size());
    return new BestDeal(best, offers, failures);
  }

  /** Waits for every answer or the deadline, whichever comes first; late calls are cancelled. */
  private List<Future<Offer>> askAll(ConversionRequest request) {
    List<Callable<Offer>> calls =
        providers.stream().<Callable<Offer>>map(provider -> () -> ask(provider, request)).toList();
    try {
      return executor.invokeAll(calls, deadline.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the providers", e);
    }
  }

  private static Offer ask(ExchangeRateProvider provider, ConversionRequest request) {
    return Offer.of(provider.name(), provider.convert(request), request.target());
  }

  private static void collect(
      String provider, Future<Offer> answer, List<Offer> offers, List<ProviderFailure> failures) {
    try {
      offers.add(answer.get());
    } catch (CancellationException e) {
      LOG.warnf("%s missed the deadline", provider);
      failures.add(new ProviderFailure(provider, Reason.TIMEOUT));
    } catch (ExecutionException e) {
      Throwable cause = e.getCause();
      LOG.warnf("%s made no offer: %s", provider, cause);
      failures.add(new ProviderFailure(provider, reasonOf(cause)));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while reading the answers", e);
    }
  }

  private static Reason reasonOf(Throwable cause) {
    return cause instanceof ProviderException failure ? failure.reason() : Reason.UNAVAILABLE;
  }
}
