package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 创建提供商请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProviderRequest {

    @NotBlank(message = "提供商名称不能为空")
    private String name;

    @NotBlank(message = "提供商类型不能为空")
    private String providerType; // openai, anthropic

    @NotBlank(message = "API密钥不能为空")
    private String apiKey;

    @NotBlank(message = "基础URL不能为空")
    private String baseUrl;

    /**
     * 是否支持Responses API
     */
    @Builder.Default
    private Boolean supportsResponsesApi = false;
}
