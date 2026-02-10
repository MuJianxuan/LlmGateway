package org.ai.llmGateway.dto;

import lombok.Builder;

/**
 * 刷新Token请求
 */
@Builder
public record RefreshTokenRequest(
    String token
) {
}
