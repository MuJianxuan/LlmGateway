package org.ai.llmGateway.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.LoginLogResponse;
import org.ai.llmGateway.dto.LoginRequest;
import org.ai.llmGateway.dto.LoginResponse;
import org.ai.llmGateway.dto.RefreshTokenRequest;
import org.ai.llmGateway.dto.RefreshTokenResponse;
import org.ai.llmGateway.dto.UserInfo;
import org.ai.llmGateway.service.AuthenticationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 认证控制器
 * 处理登录、登出、用户信息等
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationService authenticationService;

    /**
     * 用户登录
     * POST /auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        log.info("Login request for user: {}", request.getUsername());

        LoginResponse response = authenticationService.login(request, httpRequest);

        return ResponseEntity.ok(response);
    }

    /**
     * 用户登出
     * POST /auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        log.info("Logout request");

        authenticationService.logout();

        return ResponseEntity.ok().build();
    }

    /**
     * 获取当前登录用户信息
     * GET /auth/me
     */
    @GetMapping("/me")
    public ResponseEntity<UserInfo> getCurrentUser() {
        UserInfo userInfo = authenticationService.getCurrentUser();

        return ResponseEntity.ok(userInfo);
    }

    /**
     * 获取登录日志
     * GET /auth/login-logs
     */
    @GetMapping("/login-logs")
    public ResponseEntity<List<LoginLogResponse>> getLoginLogs(
            @RequestParam(defaultValue = "50") int limit) {
        List<LoginLogResponse> logs = authenticationService.getLoginLogs(limit);

        return ResponseEntity.ok(logs);
    }

    /**
     * 刷新Token
     * POST /auth/refresh-token
     */
    @PostMapping("/refresh-token")
    public ResponseEntity<RefreshTokenResponse> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        log.info("Token refresh request");

        RefreshTokenResponse response = authenticationService.refreshToken(request.token());

        if (response.needsRelogin()) {
            return ResponseEntity.status(401).body(response);
        }

        return ResponseEntity.ok(response);
    }
}
