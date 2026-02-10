package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 模型实体
 * 存储从提供商API同步的模型列表
 */
@Entity
@Table(name = "models")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 关联的提供商ID
     */
    @Column(name = "provider_id", nullable = false)
    private Long providerId;

    /**
     * 提供商名称（冗余字段，便于查询）
     */
    @Column(name = "provider_name", nullable = false, length = 50)
    private String providerName;

    /**
     * 模型ID（如: gpt-4, claude-3-opus-20240229）
     */
    @Column(name = "model_id", nullable = false, length = 100)
    private String modelId;

    /**
     * 显示名称（如: GPT-4, Claude 3 Opus）
     */
    @Column(name = "display_name", length = 100)
    private String displayName;

    /**
     * 上下文长度（token数量）
     */
    @Column(name = "context_length")
    private Integer contextLength;

    /**
     * 模型描述
     */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /**
     * 是否启用
     */
    @Column(name = "enabled", nullable = false)
    @Builder.Default
    private Boolean enabled = true;

    /**
     * 最后同步时间
     */
    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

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
