package org.ai.llmGateway.controller;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.RequestLogResponse;
import org.ai.llmGateway.entity.RequestLog;
import org.ai.llmGateway.repository.RequestLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 请求日志控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/logs")
@RequiredArgsConstructor
public class LogController {

    private final RequestLogRepository requestLogRepository;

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

        log.info("Getting logs with filters");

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
    public ResponseEntity<RequestLog> getLogDetail(@PathVariable Long id) {
        log.info("Getting log detail: id={}", id);
        RequestLog log = requestLogRepository.findById(id).orElse(null);
        return ResponseEntity.ok(log);
    }

    private RequestLogResponse toResponse(RequestLog log) {
        return RequestLogResponse.builder()
            .id(log.getId())
            .apiKeyId(log.getApiKeyId())
            .channelId(log.getChannelId())
            .protocolType(log.getProtocolType())
            .statusCode(log.getStatusCode())
            .latencyMs(log.getLatencyMs())
            .tokenCount(log.getTokenCount())
            .errorMessage(log.getErrorMessage())
            .createdAt(log.getCreatedAt())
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
