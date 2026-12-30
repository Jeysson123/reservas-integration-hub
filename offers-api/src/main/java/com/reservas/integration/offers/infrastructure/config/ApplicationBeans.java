package com.reservas.integration.offers.infrastructure.config;

import com.reservas.integration.offers.application.ExchangeRateProvider;
import com.reservas.integration.offers.application.FindBestDeal;
import com.reservas.integration.offers.application.FindBestDealService;
import io.quarkus.arc.All;
import io.quarkus.virtual.threads.VirtualThreads;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Wires the application layer, which knows nothing about Quarkus. */
public class ApplicationBeans {

  @Produces
  @ApplicationScoped
  FindBestDeal findBestDeal(
      @All List<ExchangeRateProvider> providers,
      @VirtualThreads ExecutorService executor,
      OffersConfig config) {
    return new FindBestDealService(providers, executor, config.deadline());
  }
}
