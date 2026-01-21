package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 查看完整密钥响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevealApiKeyResponse {

    private Long id;
    private String fullKey;
    private String name;
    private Boolean isLegacy;  // 是否为legacy密钥（无法查看完整值）
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
