package com.ojjudge.api.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.service.AccountRules;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动时按环境变量创建管理员。用户名已存在则不覆盖密码、角色和状态。
 *
 * @author jacobzp
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminBootstrap(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            @Value("${oj.admin.username:admin}") String adminUsername,
            @Value("${oj.admin.password:admin_change_me}") String adminPassword) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        AccountRules.requireUsername(adminUsername);    // 校验用户名
        AccountRules.requirePassword(adminPassword);    // 校验密码
        // 根据用户名查询user表
        UserEntity existing =
                userMapper.selectOne(
                        new LambdaQueryWrapper<UserEntity>()
                                .eq(UserEntity::getUsername, adminUsername));
        // 如果用户已经存在则返回
        if (existing != null) {
            log.info("Admin user {} already exists; skip bootstrap overwrite", adminUsername);
            return;
        }
        // 创建管理员用户
        LocalDateTime now = LocalDateTime.now();
        UserEntity admin = new UserEntity();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setNickname(adminUsername);
        admin.setBio("");
        admin.setRole(AccountRules.ROLE_ADMIN);
        admin.setStatus(AccountRules.STATUS_ACTIVE);
        admin.setSolvedCount(0);
        admin.setSubmitCount(0);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin.setDeleted(0);
        // 将用户插入user用户表中
        userMapper.insert(admin);
        log.info("Created bootstrap admin user {}", adminUsername);
    }
}
