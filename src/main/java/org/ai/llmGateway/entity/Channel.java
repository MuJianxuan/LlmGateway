package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 渠道配置实体
 * 代表一个可路由的LLM模型实例（提供商+模型）
 */
@Entity
@Table(name = "channels",
    uniqueConstraints = @UniqueConstraint(columnNames = "model_alias"))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 渠道名称
     */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /**
     * 关联的提供商ID
     */
    @Column(name = "provider_id", nullable = false)
    private Long providerId;

    /**
     * 模型别名（用户请求的模型名，全局唯一）
     */
    @Column(name = "model_alias", nullable = false, unique = true, length = 100)
    private String modelAlias;

    /**
     * 实际模型名（如: gpt-4, claude-3-5-sonnet）
     */
    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    /**
     * 加权轮询权重 (0-100)
     */
    @Column(name = "weight", nullable = false)
    private Integer weight = 10;

    /**
     * 请求超时时间（毫秒）
     */
    @Column(name = "timeout_ms", nullable = false)
    private Integer timeoutMs = 30000;

    /**
     * 最大重试次数
     */
    @Column(name = "max_retries", nullable = false)
    private Integer maxRetries = 3;

    /**
     * 渠道级速率限制（每分钟请求数）
     */
    @Column(name = "rate_limit_rpm", nullable = false)
    private Integer rateLimitRpm = 500;

    /**
     * 是否启用
     */
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    /**
     * 健康状态 (healthy/unhealthy)
     */
    @Column(name = "health_status", nullable = false, length = 20)
    private String healthStatus = "healthy";

    /**
     * 创建时间
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
