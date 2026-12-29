package com.ojjudge.api.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DefaultSecretWarningTest {

  @Test
  void placeholderAndBlankValuesAreDetected() {
    assertTrue(DefaultSecretWarning.isPlaceholder(null));
    assertTrue(DefaultSecretWarning.isPlaceholder(""));
    assertTrue(DefaultSecretWarning.isPlaceholder("  "));
    assertTrue(DefaultSecretWarning.isPlaceholder("CHANGE_ME_IN_ENV"));
    assertFalse(DefaultSecretWarning.isPlaceholder("dev_jwt_secret_change_me"));
  }
}
