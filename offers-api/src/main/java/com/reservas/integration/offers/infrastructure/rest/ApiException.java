package com.reservas.integration.offers.infrastructure.rest;

import jakarta.ws.rs.core.Response;

/** An error the HTTP layer raises itself. */
class ApiException extends RuntimeException {

  private final Response.Status status;

  ApiException(Response.Status status, String message) {
    super(message);
    this.status = status;
  }

  Response.Status status() {
    return status;
  }
}
