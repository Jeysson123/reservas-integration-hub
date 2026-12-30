package com.reservas.integration.offers.infrastructure.security;

/** Role names, as they appear in the "groups" claim of the token. */
public final class Role {

  /** May compare offers. */
  public static final String OFFERS_COMPARE = "OFFERS_COMPARE";

  private Role() {}
}
