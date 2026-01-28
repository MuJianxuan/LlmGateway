package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 请求日志实体
 * 记录所有API请求日志（用于监控、审计、计费）
 */
@Entity
@Table(name = "request_logs",
    indexes = {
        @Index(name = "idx_api_key_id", columnList = "api_key_id"),
        @Index(name = "idx_channel_id", columnList = "channel_id"),
        @Index(name = "idx_request_hash", columnList = "request_hash"),
        @Index(name = "idx_created_at", columnList = "created_at")
    })
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 关联的API密钥ID
     */
    @Column(name = "api_key_id", nullable = false)
    private Long apiKeyId;

    /**
     * 关联的渠道ID（失败时为NULL）
     */
    @Column(name = "channel_id")
    private Long channelId;

    /**
     * 请求内容的SHA256哈希（用于去重）
     */
    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    /**
     * 协议类型 (openai/anthropic)
     */
    @Column(name = "protocol_type", nullable = false, length = 20)
    private String protocolType;

    /**
     * 请求体JSON
     */
    @Column(name = "request_body", nullable = false, columnDefinition = "TEXT")
    private String requestBody;

    /**
     * 响应体JSON（失败时为NULL）
     */
    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    /**
     * HTTP状态码
     */
    @Column(name = "status_code", nullable = false)
    private Integer statusCode;

    /**
     * 端到端延迟（毫秒）
     */
    @Column(name = "latency_ms", nullable = false)
    private Long latencyMs;

    /**
     * Token消耗量
     */
    @Column(name = "token_count")
    private Integer tokenCount;

    /**
     * 错误信息（失败时）
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * 请求时间
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 是否为流式请求
     */
    @Column(name = "is_streaming", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isStreaming = false;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (isStreaming == null) {
            isStreaming = false;
        }
    }
}
