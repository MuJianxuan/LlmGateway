package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 提供商配置实体
 * 存储OpenAI、Anthropic等LLM提供商的配置信息
 */
@Entity
@Table(name = "providers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Provider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 提供商名称 (如: openai, anthropic)
     */
    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;

    /**
     * 提供商类型 (openai/anthropic)
     */
    @Column(name = "provider_type", nullable = false, length = 20)
    private String providerType;

    /**
     * AES-256-GCM加密的API密钥
     */
    @Column(name = "api_key_encrypted", nullable = false, columnDefinition = "TEXT")
    private String apiKeyEncrypted;

    /**
     * API基础URL
     */
    @Column(name = "base_url", nullable = false, length = 255)
    private String baseUrl;

    /**
     * 是否启用
     */
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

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

    /**
     * 是否支持Responses API
     */
    @Column(name = "supports_responses_api", nullable = false)
    private Boolean supportsResponsesApi = false;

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
