package com.ojjudge.api.service;

import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.regex.Pattern;

/**
 * 账号字段校验规则，与 P1 第 5.4 节一致。
 *
 * @author jacobzp
 */
public final class AccountRules {

    public static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{4,32}$");
    public static final String ROLE_USER = "user";
    public static final String ROLE_ADMIN = "admin";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_BANNED = "banned";

    private AccountRules() {}

    /**
     * 用户名校验
     * @param username
     */
    public static void requireUsername(String username) {
        if (username == null || !USERNAME.matcher(username).matches()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户名须为 4 到 32 位字母、数字或下划线");
        }
    }

    /**
     * 用户密码校验
     * @param password
     */
    public static void requirePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 32) {
            throw new BizException(ErrorCode.BAD_REQUEST, "密码长度须为 8 到 32 位");
        }
    }

    /**
     * 用户昵称校验
     * @param nickname
     */
    public static void requireNickname(String nickname) {
        if (nickname == null || nickname.isBlank() || nickname.length() > 32) {
            throw new BizException(ErrorCode.BAD_REQUEST, "昵称长度须为 1 到 32 位");
        }
    }

    /**
     * 用户简介校验
     * @param bio
     */
    public static void requireBio(String bio) {
        if (bio != null && bio.length() > 256) {
            throw new BizException(ErrorCode.BAD_REQUEST, "简介最长 256 位");
        }
    }
}
