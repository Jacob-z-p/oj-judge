package com.ojjudge.sandbox.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reserved internal call credential. P0 binds {@code INTERNAL_TOKEN} but does not validate it,
 * because {@code POST /internal/execute} is out of scope.
 */
@ConfigurationProperties(prefix = "internal")
public class SandboxInternalProperties {

  public static final String DEFAULT_TOKEN = "CHANGE_ME_IN_ENV";

  /** Shared secret expected later on {@code X-Internal-Token}. */
  private String token = DEFAULT_TOKEN;

  public String getToken() {
    return token;
  }

  public void setToken(String token) {
    this.token = token;
  }

  public boolean usesDefaultToken() {
    return token == null || token.isBlank() || DEFAULT_TOKEN.equals(token);
  }
}
