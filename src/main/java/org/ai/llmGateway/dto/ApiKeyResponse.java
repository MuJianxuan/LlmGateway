package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * API密钥响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyResponse {

    private Long id;
    private String keyPrefix;  // 密钥前8位
    private String fullKey;     // 完整密钥（仅创建时返回）
    private String name;
    private Boolean enabled;
    private Integer rateLimitRpm;
    private Integer rateLimitRpd;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 使用统计
    private Long todayRequestCount;
    private Long todayTokenCount;
    private LocalDateTime lastUsedAt;
}
