package org.ai.llmGateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 更新API密钥请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateApiKeyRequest {

    @NotBlank(message = "密钥名称不能为空")
    private String name;

    @Positive(message = "RPM限制必须大于0")
    private Integer rateLimitRpm;

    private Integer rateLimitRpd;

    private Boolean enabled;
}
