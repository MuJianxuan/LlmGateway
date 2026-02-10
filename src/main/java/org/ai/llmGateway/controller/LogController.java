package org.ai.llmGateway.controller;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.*;
import org.ai.llmGateway.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 请求日志控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/logs")
@RequiredArgsConstructor
public class LogController {

    private final RequestLogRepository requestLogRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ChannelRepository channelRepository;

    @GetMapping
    public ResponseEntity<Page<RequestLogResponse>> getLogs(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) String protocolType,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) Long apiKeyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

            log.info("Getting logs with filters: startTime={}, endTime={}, statusCode={}, protocolType={}, channelId={}, apiKeyId={}, page={}, size={}",
                startTime, endTime, statusCode, protocolType, channelId, apiKeyId, page, size);

        LocalDateTime start = parseDateTime(startTime);
        LocalDateTime end = parseDateTime(endTime);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<RequestLog> logs = requestLogRepository.findLogs(
            start, end, statusCode, protocolType, channelId, apiKeyId, pageable
        );

        Page<RequestLogResponse> response = logs.map(this::toResponse);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RequestLogDetailResponse> getLogDetail(@PathVariable Long id) {
        log.info("Getting log detail: id={}", id);
        RequestLog log = requestLogRepository.findById(id).orElse(null);
        if (log == null) {
            return ResponseEntity.notFound().build();
        }
        
        RequestLogDetailResponse response = toDetailResponse(log);
        return ResponseEntity.ok(response);
    }

    private RequestLogResponse toResponse(RequestLog logEntity) {
        // 获取API Key名称
        String apiKeyName = null;
        if (logEntity.getApiKeyId() != null) {
            try {
                Optional<ApiKey> apiKeyOpt = apiKeyRepository.findById(logEntity.getApiKeyId());
                if (apiKeyOpt.isPresent()) {
                    apiKeyName = apiKeyOpt.get().getName();
                }
            } catch (Exception e) {
                // 忽略关联查询失败
            }
        }
        
        // 获取渠道名称
        String channelName = null;
        if (logEntity.getChannelId() != null) {
            try {
                Optional<Channel> channelOpt = channelRepository.findById(logEntity.getChannelId());
                if (channelOpt.isPresent()) {
                    channelName = channelOpt.get().getName();
                }
            } catch (Exception e) {
                // 忽略关联查询失败
            }
        }
        
        return RequestLogResponse.builder()
            .id(logEntity.getId())
            .apiKeyId(logEntity.getApiKeyId())
            .apiKeyName(apiKeyName)
            .channelId(logEntity.getChannelId())
            .channelName(channelName)
            .protocolType(logEntity.getProtocolType())
            .statusCode(logEntity.getStatusCode())
            .latencyMs(logEntity.getLatencyMs())
            .tokenCount(logEntity.getTokenCount())
            .isStreaming(logEntity.getIsStreaming())
            .errorMessage(logEntity.getErrorMessage())
            .createdAt(logEntity.getCreatedAt())
            .build();
    }
    
    private RequestLogDetailResponse toDetailResponse(RequestLog logEntity) {
        // 获取API Key名称
        String apiKeyName = null;
        if (logEntity.getApiKeyId() != null) {
            try {
                Optional<ApiKey> apiKeyOpt = apiKeyRepository.findById(logEntity.getApiKeyId());
                if (apiKeyOpt.isPresent()) {
                    apiKeyName = apiKeyOpt.get().getName();
                }
            } catch (Exception e) {
                // 忽略关联查询失败
            }
        }
        
        // 获取渠道名称
        String channelName = null;
        if (logEntity.getChannelId() != null) {
            try {
                Optional<Channel> channelOpt = channelRepository.findById(logEntity.getChannelId());
                if (channelOpt.isPresent()) {
                    channelName = channelOpt.get().getName();
                }
            } catch (Exception e) {
                // 忽略关联查询失败
            }
        }
        
        return RequestLogDetailResponse.builder()
            .id(logEntity.getId())
            .apiKeyId(logEntity.getApiKeyId())
            .apiKeyName(apiKeyName)
            .channelId(logEntity.getChannelId())
            .channelName(channelName)
            .protocolType(logEntity.getProtocolType())
            .requestBody(logEntity.getRequestBody())
            .responseBody(logEntity.getResponseBody())
            .statusCode(logEntity.getStatusCode())
            .latencyMs(logEntity.getLatencyMs())
            .tokenCount(logEntity.getTokenCount())
            .isStreaming(logEntity.getIsStreaming())
            .errorMessage(logEntity.getErrorMessage())
            .createdAt(logEntity.getCreatedAt())
            .build();
    }

    private LocalDateTime parseDateTime(String dateTime) {
        if (dateTime == null || dateTime.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTime);
        } catch (Exception e) {
            log.warn("Failed to parse datetime: {}", dateTime, e);
            return null;
        }
    }
}
