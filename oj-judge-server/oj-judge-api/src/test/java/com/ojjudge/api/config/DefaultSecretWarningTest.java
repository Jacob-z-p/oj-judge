package com.ojjudge.api.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * {@link DefaultSecretWarning} 占位密钥识别逻辑的单元测试。
 *
 * @author jacobzp
 */
class DefaultSecretWarningTest {

    @Test
    void placeholderAndBlankValuesAreDetected() {
        assertTrue(DefaultSecretWarning.isPlaceholder(null));
        assertTrue(DefaultSecretWarning.isPlaceholder(""));
        assertTrue(DefaultSecretWarning.isPlaceholder("  "));
        assertTrue(DefaultSecretWarning.isPlaceholder("CHANGE_ME_IN_ENV"));
        assertTrue(DefaultSecretWarning.isPlaceholder("dev_internal_token_change_me"));
        assertTrue(DefaultSecretWarning.isPlaceholder("dev_jwt_secret_change_me"));
        assertTrue(DefaultSecretWarning.isPlaceholder("dev_jwt_secret_change_me_32bytes"));
        assertFalse(DefaultSecretWarning.isPlaceholder("prod_jwt_secret_value_32bytes_ok"));
    }
}
