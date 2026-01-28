package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 请求日志DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestLogResponse {

    private Long id;
    private Long apiKeyId;
    private String apiKeyName;  // 可选，需要关联查询
    private Long channelId;
    private String channelName;  // 可选
    private String protocolType;
    private Integer statusCode;
    private Long latencyMs;
    private Integer tokenCount;
    private Boolean isStreaming;  // 流式/非流式标识
    private String errorMessage;
    private LocalDateTime createdAt;
}
