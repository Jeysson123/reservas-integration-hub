package com.reservas.integration.offers.infrastructure.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.reservas.integration.offers.application.NoOffersException;
import com.reservas.integration.offers.domain.InvalidConversionException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Gives every error the same shape and keeps internal details out of the answer. */
class ErrorMappers {

  private static final Logger LOG = Logger.getLogger(ErrorMappers.class);

  /** One invalid field. */
  public record FieldError(String field, String message) {}

  @ServerExceptionMapper
  Response invalidFields(ConstraintViolationException e) {
    List<FieldError> errors =
        e.getConstraintViolations().stream().map(ErrorMappers::fieldError).toList();
    return Problem.response(400, "Bad Request", "Some fields are invalid", errors);
  }

  @ServerExceptionMapper
  Response invalidConversion(InvalidConversionException e) {
    return Problem.response(400, "Bad Request", e.getMessage(), List.of());
  }

  @ServerExceptionMapper
  Response noOffers(NoOffersException e) {
    return e.unsupportedEverywhere()
        ? Problem.response(
            422, "Unprocessable Content", "No provider supports this currency pair", e.failures())
        : Problem.response(503, "Service Unavailable", e.getMessage(), e.failures());
  }

  @ServerExceptionMapper
  Response api(ApiException e) {
    return Problem.response(
        e.status().getStatusCode(), e.status().getReasonPhrase(), e.getMessage(), List.of());
  }

  /** Quarkus has its own mapper for the mismatch, so it must be named to be replaced. */
  @ServerExceptionMapper({MismatchedInputException.class, JsonProcessingException.class})
  Response unreadableJson(JsonProcessingException e) {
    return Problem.response(400, "Bad Request", "The body is not valid JSON", List.of());
  }

  @ServerExceptionMapper
  Response http(WebApplicationException e) {
    if (e.getCause() instanceof JsonProcessingException) {
      return Problem.response(400, "Bad Request", "The body is not valid JSON", List.of());
    }
    var status = e.getResponse().getStatusInfo();
    return Problem.response(
        status.getStatusCode(), status.getReasonPhrase(), status.getReasonPhrase(), List.of());
  }

  @ServerExceptionMapper
  Response unexpected(RuntimeException e) {
    LOG.error("Unexpected error", e);
    return Problem.response(500, "Internal Server Error", "Unexpected error", List.of());
  }

  private static FieldError fieldError(ConstraintViolation<?> violation) {
    String path = violation.getPropertyPath().toString();
    return new FieldError(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
  }
}
