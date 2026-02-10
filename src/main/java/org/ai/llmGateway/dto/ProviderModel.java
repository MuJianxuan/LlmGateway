package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提供商模型DTO（从提供商API获取的模型信息）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderModel {
    private String id;
    private String displayName;
    private Integer contextLength;
    private String description;
}
