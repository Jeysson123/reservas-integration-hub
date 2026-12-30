package com.reservas.integration.offers.infrastructure.rest;

import com.reservas.integration.offers.application.FindBestDeal;
import com.reservas.integration.offers.domain.BestDeal;
import com.reservas.integration.offers.domain.ConversionRequest;
import com.reservas.integration.offers.domain.Offer;
import com.reservas.integration.offers.domain.ProviderFailure;
import com.reservas.integration.offers.infrastructure.security.Role;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Compares the offers of every provider. */
@Path("/api/v1/offers/best")
@RolesAllowed(Role.OFFERS_COMPARE)
@RunOnVirtualThread
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Offers")
public class BestDealResource {

  private final FindBestDeal findBestDeal;

  public BestDealResource(FindBestDeal findBestDeal) {
    this.findBestDeal = findBestDeal;
  }

  @POST
  @Operation(summary = "Get the highest converted amount among all providers")
  public BestDealResponse best(@NotNull @Valid BestDealRequest body) {
    var request = ConversionRequest.of(body.sourceCurrency(), body.targetCurrency(), body.amount());
    return BestDealResponse.from(body, findBestDeal.find(request));
  }

  /** Request body. */
  public record BestDealRequest(
      @Schema(examples = "USD")
          @NotNull
          @Pattern(regexp = "[A-Z]{3}", message = "must be a three-letter ISO 4217 code")
          String sourceCurrency,
      @Schema(examples = "DOP")
          @NotNull
          @Pattern(regexp = "[A-Z]{3}", message = "must be a three-letter ISO 4217 code")
          String targetCurrency,
      @Schema(examples = "1000") @NotNull @Positive @Digits(integer = 15, fraction = 2)
          BigDecimal amount) {}

  /** Response body. */
  public record BestDealResponse(
      String sourceCurrency,
      String targetCurrency,
      BigDecimal amount,
      Offer bestOffer,
      List<Offer> offers,
      List<ProviderFailure> failedProviders) {

    static BestDealResponse from(BestDealRequest request, BestDeal deal) {
      return new BestDealResponse(
          request.sourceCurrency(),
          request.targetCurrency(),
          request.amount(),
          deal.best(),
          deal.offers(),
          deal.failures());
    }
  }
}
