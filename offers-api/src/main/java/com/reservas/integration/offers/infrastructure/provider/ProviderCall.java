package com.reservas.integration.offers.infrastructure.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.reservas.integration.offers.application.ProviderException;
import com.reservas.integration.offers.application.UnsupportedPairException;
import com.reservas.integration.offers.domain.ProviderFailure.Reason;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.xml.bind.JAXBException;
import java.math.BigDecimal;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** Turns whatever can go wrong in an HTTP call into a {@link ProviderException}. */
final class ProviderCall {

  static final int UNPROCESSABLE = 422;

  private ProviderCall() {}

  static <T> T execute(Supplier<T> call) {
    T body;
    try {
      body = call.get();
    } catch (WebApplicationException e) {
      throw fromStatus(e);
    } catch (RuntimeException e) {
      throw fromCause(e);
    }
    if (body == null) {
      throw new ProviderException(Reason.INVALID_RESPONSE, "Empty response");
    }
    return body;
  }

  /** Accepts only amounts and rates greater than zero. */
  static BigDecimal requirePositive(BigDecimal value, String field) {
    if (value == null || value.signum() <= 0) {
      throw new ProviderException(Reason.INVALID_RESPONSE, "Missing or invalid " + field);
    }
    return value;
  }

  private static ProviderException fromStatus(WebApplicationException e) {
    int status = e.getResponse().getStatus();
    if (status == UNPROCESSABLE) {
      return new UnsupportedPairException("Currency pair not supported");
    }
    // The client reports an unreadable body as an exception that keeps the original 2xx status.
    boolean unreadable =
        e.getResponse().getStatusInfo().getFamily() == Response.Status.Family.SUCCESSFUL;
    Reason reason = unreadable ? Reason.INVALID_RESPONSE : Reason.UNAVAILABLE;
    return new ProviderException(reason, "HTTP status " + status, e);
  }

  /** The clients wrap the real problem in different exceptions, so the causes are inspected. */
  private static ProviderException fromCause(RuntimeException e) {
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      if (cause instanceof JsonProcessingException || cause instanceof JAXBException) {
        return new ProviderException(Reason.INVALID_RESPONSE, "Unreadable response", e);
      }
      if (cause instanceof TimeoutException) {
        return new ProviderException(Reason.TIMEOUT, "No answer in time", e);
      }
    }
    return new ProviderException(Reason.UNAVAILABLE, "Call failed", e);
  }
}
