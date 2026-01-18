package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 模型响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelResponse {
    private Long id;
    private Long providerId;
    private String providerName;
    private String modelId;
    private String displayName;
    private Integer contextLength;
    private String description;
    private Boolean enabled;
    private LocalDateTime lastSyncedAt;
    private LocalDateTime createdAt;
}
