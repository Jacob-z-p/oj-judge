package com.ojjudge.api.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * JWT 密钥长度校验。
 *
 * @author jacobzp
 */
class JwtConfigTest {

    @Test
    void rejectsSecretShorterThan32Bytes() {
        assertThrows(
                IllegalStateException.class, () -> JwtConfig.hmacKey("dev_jwt_secret_change_me"));
    }

    @Test
    void acceptsSecretOf32Bytes() {
        assertDoesNotThrow(() -> JwtConfig.hmacKey("dev_jwt_secret_change_me_32bytes"));
    }
}
