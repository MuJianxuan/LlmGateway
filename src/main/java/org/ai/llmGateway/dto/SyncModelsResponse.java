package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 同步模型响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncModelsResponse {
    private Long providerId;
    private String providerName;
    private Integer totalModels;
    private Integer syncedModels;
    private Integer failedModels;
    private Integer deletedModels;
    private LocalDateTime syncedAt;
    private String errorMessage;
    private Boolean success;
}
