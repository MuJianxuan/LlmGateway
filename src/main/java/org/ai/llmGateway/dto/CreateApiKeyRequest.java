package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Positive;

/**
 * 创建API密钥请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateApiKeyRequest {

    @jakarta.validation.constraints.NotBlank(message = "密钥名称不能为空")
    private String name;

    @Positive(message = "RPM限制必须大于0")
    private Integer rateLimitRpm;

    private Integer rateLimitRpd;
}
