package com.reservas.integration.offers.infrastructure.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.ws.rs.core.Response;
import java.util.List;

/** Error body, as defined by RFC 9457. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record Problem(String title, int status, String detail, List<?> errors) {

  static final String MEDIA_TYPE = "application/problem+json";

  static Response response(int status, String title, String detail, List<?> errors) {
    return Response.status(status)
        .type(MEDIA_TYPE)
        .entity(new Problem(title, status, detail, errors))
        .build();
  }
}
