package com.ojjudge.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 当仍在使用占位密钥或默认管理员口令时打印警告。不阻止启动。JWT 长度不足由 {@link JwtConfig} 拒绝启动。
 *
 * @author jacobzp
 */
@Component
public class DefaultSecretWarning implements ApplicationRunner {

    static final String PLACEHOLDER = "CHANGE_ME_IN_ENV";
    static final String DEV_INTERNAL_TOKEN = "dev_internal_token_change_me";
    static final String DEV_JWT_SECRET = "dev_jwt_secret_change_me_32bytes";
    static final String LEGACY_DEV_JWT_SECRET = "dev_jwt_secret_change_me";
    static final String DEV_ADMIN_PASSWORD = "admin_change_me";

    private static final Logger log = LoggerFactory.getLogger(DefaultSecretWarning.class);

    private final String jwtSecret;
    private final String internalToken;
    private final String adminPassword;

    public DefaultSecretWarning(
            @Value("${jwt.secret:CHANGE_ME_IN_ENV}") String jwtSecret,
            @Value("${internal.token:dev_internal_token_change_me}") String internalToken,
            @Value("${oj.admin.password:admin_change_me}") String adminPassword) {
        this.jwtSecret = jwtSecret;
        this.internalToken = internalToken;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        warnIfPlaceholder("JWT_SECRET", jwtSecret);
        warnIfPlaceholder("INTERNAL_TOKEN", internalToken);
        if (DEV_ADMIN_PASSWORD.equals(adminPassword)) {
            log.warn(
                    "ADMIN_PASSWORD is still the default placeholder; change it after first login before production");
        }
    }

    static boolean isPlaceholder(String value) {
        return value == null
                || value.isBlank()
                || PLACEHOLDER.equals(value)
                || DEV_INTERNAL_TOKEN.equals(value)
                || DEV_JWT_SECRET.equals(value)
                || LEGACY_DEV_JWT_SECRET.equals(value);
    }

    private void warnIfPlaceholder(String name, String value) {
        if (isPlaceholder(value)) {
            log.warn(
                    "{} is still the default placeholder; set a real value in the environment before production",
                    name);
        }
    }
}
