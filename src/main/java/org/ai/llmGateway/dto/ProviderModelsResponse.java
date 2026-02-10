package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 提供商模型列表响应DTO（含同步状态）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderModelsResponse {
    /**
     * 提供商ID
     */
    private Long providerId;

    /**
     * 提供商名称
     */
    private String providerName;

    /**
     * 可用模型列表（含同步状态）
     */
    private List<ModelSelectionItem> availableModels;
}
