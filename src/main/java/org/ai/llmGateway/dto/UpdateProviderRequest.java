package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

    /**
     * 更新提供商请求
     */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProviderRequest {
    
    private String baseUrl;
    
    private String apiKey;

    /**
     * 是否支持Responses API
     */
    private Boolean supportsResponsesApi;
}
