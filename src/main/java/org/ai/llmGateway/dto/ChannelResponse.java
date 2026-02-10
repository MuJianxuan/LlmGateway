package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 渠道响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelResponse {

    private Long id;
    private String name;
    private Long providerId;
    private String providerName;
    private String modelAlias;
    private String modelName;
    private Integer weight;
    private Integer timeoutMs;
    private Integer maxRetries;
    private Integer rateLimitRpm;
    private Boolean enabled;
    private String healthStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 统计数据（可选）
    private Long requestCount;
    private Long successCount;
    private Double successRate;
    private Double averageLatency;
}
