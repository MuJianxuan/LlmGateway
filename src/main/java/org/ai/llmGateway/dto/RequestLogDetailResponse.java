package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 请求日志详情DTO
 * 用于显示完整的请求和响应内容
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestLogDetailResponse {

    private Long id;
    private Long apiKeyId;
    private String apiKeyName;
    private Long channelId;
    private String channelName;
    private String protocolType;
    private String requestBody;     // 完整请求体JSON
    private String responseBody;    // 完整响应体JSON
    private Integer statusCode;
    private Long latencyMs;
    private Integer tokenCount;
    private Boolean isStreaming;
    private String errorMessage;
    private LocalDateTime createdAt;
}