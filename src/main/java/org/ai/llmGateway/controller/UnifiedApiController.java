package org.ai.llmGateway.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.entity.RequestLog;
import org.ai.llmGateway.exception.RateLimitExceededException;
import org.ai.llmGateway.service.*;
import org.ai.llmGateway.service.LlmProviderService.LlmResponse;
import org.ai.llmGateway.util.CryptoUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 统一API控制器
 * 提供OpenAI和Anthropic协议的统一接入
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class UnifiedApiController {

    private final ApiKeyService apiKeyService;
    private final ChannelService channelService;
    private final ProviderService providerService;
    private final MonitorService monitorService;
    private final LlmProviderService llmProviderService;
    private final ObjectMapper objectMapper;

    /**
     * POST /v1/chat/completions - OpenAI Chat Completions协议
     */
    @PostMapping("/v1/chat/completions")
    public ResponseEntity<?> handleOpenAIChatCompletions(
            @RequestBody JsonNode requestBody,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();

        log.info("[{}] OpenAI chat completions request", requestId);

        // 认证
        ApiKey apiKey = authenticate(authHeader);

        // 速率限制检查
        try {
            monitorService.checkRateLimit(apiKey);
        } catch (RateLimitExceededException e) {
            log.warn("[{}] Rate limit exceeded for key: {}", requestId, apiKey.getId());
            return ResponseEntity.status(429).headers(headers -> {
                headers.add("x-ratelimit-reset", String.valueOf(e.getResetTime()));
            }).body(createErrorResponse("rate_limit_exceeded", "Rate limit exceeded"));
        }

        // 提取模型名称
        String modelAlias = requestBody.has("model") ? requestBody.get("model").asText() : null;
        if (modelAlias == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("invalid_request", "Model is required"));
        }

        // 选择渠道
        Channel channel = channelService.getChannelByModelAlias(modelAlias);
        if (channel == null) {
            log.warn("[{}] Model not found: {}", requestId, modelAlias);
            return ResponseEntity.badRequest().body(createErrorResponse("invalid_request", "Model not found: " + modelAlias));
        }

        // 获取提供商
        Provider provider = providerService.getProvider(channel.getProviderId());
        if (provider == null) {
            log.warn("[{}] Provider not found: {}", requestId, channel.getProviderId());
            return ResponseEntity.status(500).body(createErrorResponse("internal_error", "Provider not found"));
        }

        // 记录请求日志（异步）
        RequestLog logEntry = new RequestLog();
        logEntry.setApiKeyId(apiKey.getId());
        logEntry.setChannelId(channel.getId());
        logEntry.setRequestHash(CryptoUtil.sha256Hash(requestBody.toString()));
        logEntry.setProtocolType("openai");
        logEntry.setRequestBody(requestBody.toString());
        logEntry.setStatusCode(200);
        logEntry.setLatencyMs(0L);
        logEntry.setCreatedAt(LocalDateTime.now());

        // 调用LLM提供商API
        LlmResponse llmResponse = llmProviderService.callLlm(channel, provider, requestBody, "openai");

        if (!llmResponse.isSuccess()) {
            log.error("[{}] LLM call failed: {}", requestId, llmResponse.getError());
            logEntry.setStatusCode(llmResponse.getStatusCode());
            logEntry.setErrorMessage(llmResponse.getError());
            monitorService.logRequest(logEntry);
            return ResponseEntity.status(llmResponse.getStatusCode())
                    .body(createErrorResponse("api_error", llmResponse.getError()));
        }

        long endTime = System.currentTimeMillis();
        logEntry.setLatencyMs(endTime - startTime);
        logEntry.setTokenCount(llmResponse.getTokenCount());

        // 异步记录日志
        monitorService.logRequest(logEntry);

        try {
            Object response = objectMapper.readValue(llmResponse.getResponse(), Object.class);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[{}] Failed to parse response", requestId, e);
            return ResponseEntity.status(500).body(createErrorResponse("internal_error", "Failed to parse response"));
        }
    }

    /**
     * POST /v1/messages - Anthropic Messages协议
     */
    @PostMapping("/v1/messages")
    public ResponseEntity<?> handleAnthropicMessages(
            @RequestBody JsonNode requestBody,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();

        log.info("[{}] Anthropic messages request", requestId);

        // 认证
        ApiKey apiKey = authenticate(authHeader);

        // 速率限制检查
        try {
            monitorService.checkRateLimit(apiKey);
        } catch (RateLimitExceededException e) {
            log.warn("[{}] Rate limit exceeded for key: {}", requestId, apiKey.getId());
            return ResponseEntity.status(429).headers(headers -> {
                headers.add("x-ratelimit-reset", String.valueOf(e.getResetTime()));
            }).body(createAnthropicErrorResponse("rate_limit_error", "Rate limit exceeded"));
        }

        // 提取模型名称
        String modelAlias = requestBody.has("model") ? requestBody.get("model").asText() : null;
        if (modelAlias == null) {
            return ResponseEntity.badRequest().body(createAnthropicErrorResponse("invalid_request_error", "Model is required"));
        }

        // 选择渠道
        Channel channel = channelService.getChannelByModelAlias(modelAlias);
        if (channel == null) {
            log.warn("[{}] Model not found: {}", requestId, modelAlias);
            return ResponseEntity.badRequest().body(createAnthropicErrorResponse("invalid_request_error", "Model not found: " + modelAlias));
        }

        // 获取提供商
        Provider provider = providerService.getProvider(channel.getProviderId());
        if (provider == null) {
            log.warn("[{}] Provider not found: {}", requestId, channel.getProviderId());
            return ResponseEntity.status(500).body(createAnthropicErrorResponse("internal_error", "Provider not found"));
        }

        // 记录请求日志（异步）
        RequestLog logEntry = new RequestLog();
        logEntry.setApiKeyId(apiKey.getId());
        logEntry.setChannelId(channel.getId());
        logEntry.setRequestHash(CryptoUtil.sha256Hash(requestBody.toString()));
        logEntry.setProtocolType("anthropic");
        logEntry.setRequestBody(requestBody.toString());
        logEntry.setStatusCode(200);
        logEntry.setLatencyMs(0L);
        logEntry.setCreatedAt(LocalDateTime.now());

        // 调用LLM提供商API
        LlmResponse llmResponse = llmProviderService.callLlm(channel, provider, requestBody, "anthropic");

        if (!llmResponse.isSuccess()) {
            log.error("[{}] LLM call failed: {}", requestId, llmResponse.getError());
            logEntry.setStatusCode(llmResponse.getStatusCode());
            logEntry.setErrorMessage(llmResponse.getError());
            monitorService.logRequest(logEntry);
            return ResponseEntity.status(llmResponse.getStatusCode())
                    .body(createAnthropicErrorResponse("api_error", llmResponse.getError()));
        }

        long endTime = System.currentTimeMillis();
        logEntry.setLatencyMs(endTime - startTime);
        logEntry.setTokenCount(llmResponse.getTokenCount());

        // 异步记录日志
        monitorService.logRequest(logEntry);

        try {
            Object response = objectMapper.readValue(llmResponse.getResponse(), Object.class);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[{}] Failed to parse response", requestId, e);
            return ResponseEntity.status(500).body(createAnthropicErrorResponse("internal_error", "Failed to parse response"));
        }
    }

    /**
     * 认证API密钥
     */
    private ApiKey authenticate(String authHeader) {
        return apiKeyService.authenticate(authHeader);
    }

    /**
     * 创建OpenAI格式错误响应
     */
    private Map<String, Object> createErrorResponse(String code, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("code", code);
        error.put("message", message);
        
        Map<String, Object> response = new HashMap<>();
        response.put("error", error);
        return response;
    }

    /**
     * 创建Anthropic格式错误响应
     */
    private Map<String, Object> createAnthropicErrorResponse(String type, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("type", type);
        error.put("message", message);
        
        return error;
    }
}
