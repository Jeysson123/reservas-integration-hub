package com.reservas.integration.offers.infrastructure.rest;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

/** Tags the log lines of a request, and its response, with the same identifier. */
class CorrelationIdFilter {

  static final String HEADER = "X-Correlation-Id";
  private static final String KEY = "correlationId";
  private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9-]{1,64}");

  /** Ignores identifiers that could forge log lines. */
  @ServerRequestFilter(preMatching = true)
  void assign(ContainerRequestContext request) {
    String received = request.getHeaderString(HEADER);
    boolean usable = received != null && SAFE.matcher(received).matches();
    String id = usable ? received : UUID.randomUUID().toString();
    request.setProperty(KEY, id);
    MDC.put(KEY, id);
  }

  @ServerResponseFilter
  void echo(ContainerRequestContext request, ContainerResponseContext response) {
    Object id = request.getProperty(KEY);
    if (id != null) {
      response.getHeaders().putSingle(HEADER, id);
    }
  }
}
