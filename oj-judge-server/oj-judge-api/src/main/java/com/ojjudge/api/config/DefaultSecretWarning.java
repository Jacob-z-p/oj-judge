package com.ojjudge.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Warns when placeholder secrets are still in use. Does not block startup. */
@Component
public class DefaultSecretWarning implements ApplicationRunner {

  static final String PLACEHOLDER = "CHANGE_ME_IN_ENV";

  private static final Logger log = LoggerFactory.getLogger(DefaultSecretWarning.class);

  private final String jwtSecret;
  private final String internalToken;

  public DefaultSecretWarning(
      @Value("${jwt.secret:CHANGE_ME_IN_ENV}") String jwtSecret,
      @Value("${internal.token:CHANGE_ME_IN_ENV}") String internalToken) {
    this.jwtSecret = jwtSecret;
    this.internalToken = internalToken;
  }

  @Override
  public void run(ApplicationArguments args) {
    warnIfPlaceholder("JWT_SECRET", jwtSecret);
    warnIfPlaceholder("INTERNAL_TOKEN", internalToken);
  }

  static boolean isPlaceholder(String value) {
    return value == null || value.isBlank() || PLACEHOLDER.equals(value);
  }

  private void warnIfPlaceholder(String name, String value) {
    if (isPlaceholder(value)) {
      log.warn(
          "{} is still the default placeholder; set a real value in the environment before production",
          name);
    }
  }
}
