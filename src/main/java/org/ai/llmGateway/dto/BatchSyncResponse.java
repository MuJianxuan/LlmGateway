package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 批量同步响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchSyncResponse {
    private Integer totalProviders;
    private Integer successProviders;
    private Integer failedProviders;
    private Integer totalModels;
    private LocalDateTime completedAt;
    private List<SyncModelsResponse> results;
}
