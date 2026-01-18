package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 创建渠道请求DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateChannelRequest {

    @NotBlank(message = "渠道名称不能为空")
    private String name;

    @NotNull(message = "提供商ID不能为空")
    private Long providerId;

    @NotBlank(message = "模型名称不能为空")
    private String modelName;

    @NotBlank(message = "模型别名不能为空")
    private String modelAlias;

    @Positive(message = "权重必须大于0")
    private Integer weight;

    private Integer timeoutMs;

    private Integer maxRetries;

    private Integer rateLimitRpm;
}
