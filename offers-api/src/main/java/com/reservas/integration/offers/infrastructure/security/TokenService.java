package com.reservas.integration.offers.infrastructure.security;

import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.util.KeyUtils;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Optional;

/** Checks credentials and issues signed tokens. */
@ApplicationScoped
public class TokenService {

  private final SecurityConfig config;

  public TokenService(SecurityConfig config) {
    this.config = config;
  }

  /** Returns a token, or empty when the credentials are wrong. */
  public Optional<String> issue(String username, String password) {
    return Optional.ofNullable(config.users().get(username))
        .filter(user -> sameText(user.password(), password))
        .map(user ->
            Jwt.issuer(config.issuer())
                .upn(username)
                .subject(username)
                .groups(user.roles())
                .expiresIn(config.tokenTtl())
                .sign(KeyUtils.createSecretKeyFromEncodedSecret(config.jwtSecret())));
  }

  public Duration timeToLive() {
    return config.tokenTtl();
  }

  /** Constant-time comparison, so the response time says nothing about the password. */
  private static boolean sameText(String expected, String actual) {
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
  }
}
