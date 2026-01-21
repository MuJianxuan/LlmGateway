package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * API密钥实体
 * 存储客户端API网关密钥
 */
@Entity
@Table(name = "api_keys")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * SHA256哈希的密钥（遗留字段，用于向后兼容）
     * @deprecated 使用 keyEncrypted 替代
     */
    @Column(name = "key_hash", length = 64, nullable = true)
    @Deprecated
    private String keyHash;

    /**
     * AES-256-GCM加密的完整密钥
     */
    @Column(name = "key_encrypted")
    private String keyEncrypted;

    /**
     * 密钥名称（便于识别）
     */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /**
     * 是否启用
     */
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    /**
     * 是否为legacy密钥（使用SHA256哈希）
     */
    @Column(name = "is_legacy", nullable = false)
    private Boolean isLegacy = true;

    /**
     * 每分钟请求限制
     */
    @Column(name = "rate_limit_rpm", nullable = false)
    private Integer rateLimitRpm = 1000;

    /**
     * 每天请求限制（0表示无限制）
     */
    @Column(name = "rate_limit_rpd", nullable = false)
    private Integer rateLimitRpd = 10000;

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

    /**
     * 判断是否为加密密钥（可解密）
     */
    public boolean isEncrypted() {
        return !this.isLegacy && this.keyEncrypted != null;
    }
}
