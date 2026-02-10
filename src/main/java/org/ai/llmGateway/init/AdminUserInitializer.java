package org.ai.llmGateway.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.User;
import org.ai.llmGateway.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 管理员用户初始化器
 * 应用启动时自动创建默认管理员账号
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminUserInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String DEFAULT_USERNAME = "admin";
    private static final String DEFAULT_PASSWORD = "admin123";
    private static final String DEFAULT_ROLE = "ADMIN";

    @Override
    public void run(ApplicationArguments args) {
        // 检查是否已存在用户
        if (userRepository.count() == 0) {
            createDefaultAdmin();
        } else {
            log.info("Users already exist, skipping default admin creation");
        }
    }

    /**
     * 创建默认管理员账号
     */
    private void createDefaultAdmin() {
        log.info("Creating default admin user...");

        // 加密密码
        String encodedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);

        // 创建用户
        User admin = User.builder()
                .username(DEFAULT_USERNAME)
                .passwordHash(encodedPassword)
                .role(DEFAULT_ROLE)
                .enabled(true)
                .build();

        userRepository.save(admin);

        log.info("Default admin user created successfully");
        log.warn("⚠️  DEFAULT ADMIN CREDENTIALS ⚠️");
        log.warn("Username: {}", DEFAULT_USERNAME);
        log.warn("Password: {}", DEFAULT_PASSWORD);
        log.warn("⚠️  PLEASE CHANGE THE PASSWORD AFTER FIRST LOGIN ⚠️");
    }
}
