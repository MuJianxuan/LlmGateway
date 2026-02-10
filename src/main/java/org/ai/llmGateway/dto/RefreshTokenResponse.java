package org.ai.llmGateway.dto;

import lombok.Builder;

/**
 * 刷新Token响应
 */
@Builder
public record RefreshTokenResponse(
    String token,
    String type,
    long expiresIn,
    boolean needsRelogin  // 是否需要重新登录（token已过期太久）
) {
}
