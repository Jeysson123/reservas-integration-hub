package com.reservas.integration.offers.infrastructure.rest;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.reservas.integration.offers.infrastructure.security.TokenService;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.logging.Logger;

/** Exchanges credentials for a token. The only endpoint that takes no token. */
@Path("/api/v1/auth/token")
@PermitAll
@RunOnVirtualThread
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Authentication")
public class TokenResource {

  private static final Logger LOG = Logger.getLogger(TokenResource.class);

  private final TokenService tokens;

  public TokenResource(TokenService tokens) {
    this.tokens = tokens;
  }

  @POST
  @Operation(summary = "Get an access token")
  public TokenResponse token(@NotNull @Valid Credentials credentials) {
    return tokens
        .issue(credentials.username(), credentials.password())
        .map(token -> new TokenResponse(token, "Bearer", tokens.timeToLive().toSeconds()))
        .orElseThrow(() -> {
          LOG.warn("Rejected a login attempt");
          return new ApiException(Response.Status.UNAUTHORIZED, "Wrong username or password");
        });
  }

  /** Request body. */
  public record Credentials(@NotBlank String username, @NotBlank String password) {}

  /** Response body, named as in OAuth 2.0. */
  public record TokenResponse(
      @JsonProperty("access_token") String accessToken,
      @JsonProperty("token_type") String tokenType,
      @JsonProperty("expires_in") long expiresIn) {}
}
