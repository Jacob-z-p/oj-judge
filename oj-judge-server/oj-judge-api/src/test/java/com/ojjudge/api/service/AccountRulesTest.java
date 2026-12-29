package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ojjudge.common.error.BizException;
import org.junit.jupiter.api.Test;

/**
 * 用户名与密码规则。
 *
 * @author jacobzp
 */
class AccountRulesTest {

    @Test
    void acceptsValidUsernameAndPassword() {
        assertDoesNotThrow(() -> AccountRules.requireUsername("alice_01"));
        assertDoesNotThrow(() -> AccountRules.requirePassword("password1"));
    }

    @Test
    void rejectsInvalidUsernameAndPassword() {
        assertThrows(BizException.class, () -> AccountRules.requireUsername("ab"));
        assertThrows(BizException.class, () -> AccountRules.requirePassword("short"));
    }
}
