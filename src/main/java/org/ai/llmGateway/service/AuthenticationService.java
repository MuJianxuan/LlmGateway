package org.ai.llmGateway.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.LoginLog;
import org.ai.llmGateway.entity.User;
import org.ai.llmGateway.exception.UnauthorizedException;
import org.ai.llmGateway.repository.LoginLogRepository;
import org.ai.llmGateway.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证服务
 * 处理用户登录、登出、Token验证等
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final LoginLogRepository loginLogRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /**
     * 用户登录
     */
    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String username = request.getUsername();
        String password = request.getPassword();
        boolean rememberMe = Boolean.TRUE.equals(request.getRememberMe());

        log.info("User login attempt: {}", username);

        // 记录登录尝试
        LoginLog loginLog = new LoginLog();
        loginLog.setUsername(username);
        loginLog.setIpAddress(getClientIp(httpRequest));
        loginLog.setUserAgent(httpRequest.getHeader("User-Agent"));
        loginLog.setLoginTime(LocalDateTime.now());

        try {
            // 使用Spring Security进行认证
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );

            // 认证成功，获取用户信息
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UnauthorizedException("User not found"));

            // 检查用户是否启用
            if (!user.getEnabled()) {
                loginLog.setSuccess(false);
                loginLog.setFailureReason("User account is disabled");
                loginLogRepository.save(loginLog);
                throw new UnauthorizedException("User account is disabled");
            }

            // 生成Token
            String token = jwtService.generateToken(user, rememberMe);
            long expiresIn = jwtService.getExpirationTime(rememberMe);

            // 更新登录日志
            loginLog.setUserId(user.getId());
            loginLog.setSuccess(true);
            loginLogRepository.save(loginLog);

            log.info("User logged in successfully: {}, rememberMe: {}", username, rememberMe);

            // 构建响应
            UserInfo userInfo = UserInfo.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .role(user.getRole())
                    .lastLoginAt(LocalDateTime.now())
                    .build();

            return LoginResponse.builder()
                    .token(token)
                    .type("Bearer")
                    .expiresIn(expiresIn)
                    .user(userInfo)
                    .build();

        } catch (AuthenticationException e) {
            // 认证失败
            loginLog.setSuccess(false);
            loginLog.setFailureReason("Invalid username or password");
            loginLogRepository.save(loginLog);

            log.warn("User login failed: {}", username);
            throw new UnauthorizedException("Invalid username or password");
        }
    }

    /**
     * 获取当前登录用户信息
     */
    public UserInfo getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("User not authenticated");
        }

        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        // 获取最后一次登录时间
        LoginLog lastLogin = loginLogRepository.findRecentLogs(1)
                .stream()
                .filter(log -> log.getUsername().equals(username))
                .findFirst()
                .orElse(null);

        return UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .lastLoginAt(lastLogin != null ? lastLogin.getLoginTime() : null)
                .build();
    }

    /**
     * 获取登录日志
     */
    public List<LoginLogResponse> getLoginLogs(int limit) {
        return loginLogRepository.findRecentLogs(limit).stream()
                .map(this::toLoginLogResponse)
                .collect(Collectors.toList());
    }

    /**
     * 登出（客户端删除Token即可）
     */
    public void logout() {
        SecurityContextHolder.clearContext();
        log.info("User logged out");
    }

    /**
     * 刷新Token
     * 如果原token在刷新窗口期内，则生成新token
     * 如果原token已过期太久，则需要重新登录
     */
    @Transactional
    public RefreshTokenResponse refreshToken(String oldToken) {
        log.info("Token refresh request");

        // 检查原token是否有效
        if (!jwtService.validateToken(oldToken)) {
            log.warn("Invalid token provided for refresh");
            return RefreshTokenResponse.builder()
                    .needsRelogin(true)
                    .build();
        }

        // 检查原token是否已过期
        if (jwtService.isTokenExpired(oldToken)) {
            log.warn("Expired token provided for refresh");
            return RefreshTokenResponse.builder()
                    .needsRelogin(true)
                    .build();
        }

        // 检查是否在刷新窗口期内
        if (!jwtService.shouldRefreshToken(oldToken)) {
            log.info("Token not in refresh window, returning existing token");
            // 不在刷新窗口期，不需要刷新
            return RefreshTokenResponse.builder()
                    .token(oldToken)
                    .type("Bearer")
                    .expiresIn(jwtService.getExpirationTime(false))
                    .needsRelogin(false)
                    .build();
        }

        // 生成新token
        String newToken = jwtService.refreshToken(oldToken);
        long expiresIn = jwtService.getExpirationTime(false);

        log.info("Token refreshed successfully");

        return RefreshTokenResponse.builder()
                .token(newToken)
                .type("Bearer")
                .expiresIn(expiresIn)
                .needsRelogin(false)
                .build();
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多个IP的情况（取第一个）
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    /**
     * 转换为登录日志响应DTO
     */
    private LoginLogResponse toLoginLogResponse(LoginLog log) {
        return LoginLogResponse.builder()
                .id(log.getId())
                .username(log.getUsername())
                .loginTime(log.getLoginTime())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .success(log.getSuccess())
                .failureReason(log.getFailureReason())
                .build();
    }
}
