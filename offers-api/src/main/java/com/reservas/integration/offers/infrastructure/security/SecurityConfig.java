package com.reservas.integration.offers.infrastructure.security;

import io.smallrye.config.ConfigMapping;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/** Users and token settings. Invalid values stop the application at startup. */
@ConfigMapping(prefix = "security")
public interface SecurityConfig {

  /** Base64url text. HS256 needs a key of at least 256 bits, which is 43 characters. */
  @Pattern(regexp = "[A-Za-z0-9_-]{43,}", message = "must be at least 43 base64url characters")
  String jwtSecret();

  @NotBlank
  String issuer();

  Duration tokenTtl();

  Map<String, User> users();

  /** One user. */
  interface User {
    @NotBlank
    String password();

    Set<String> roles();
  }
}
