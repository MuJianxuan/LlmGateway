package org.ai.llmGateway.controller;

import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 系统健康检查控制器
 * 提供简单的心跳检测端点
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HealthController {

    /**
     * 健康检查端点
     * 返回服务当前状态
     *
     * @return 健康状态响应
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        log.debug("Health check requested");

        HealthResponse response = HealthResponse.builder()
                .status("ok")
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * 健康检查响应DTO
     */
    @Data
    @Builder
    public static class HealthResponse {
        /**
         * 健康状态：ok 表示正常
         */
        private String status;

        /**
         * 检测时间戳
         */
        private LocalDateTime timestamp;
    }
}
