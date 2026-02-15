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
import org.ai.llmGateway.util.StreamLogCollector;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.servlet.http.HttpServletRequest;
import reactor.core.publisher.Flux;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.io.IOException;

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
    private final ModelService modelService;
    private final MonitorService monitorService;
    private final LlmProviderService llmProviderService;
    private final ObjectMapper objectMapper;
    private final StreamLogCollector streamLogCollector;

    /**
     * POST /v1/chat/completions - OpenAI Chat Completions协议
     */
    @PostMapping("/v1/chat/completions")
    public Object handleOpenAIChatCompletions(
            @RequestBody JsonNode requestBody,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();

        // 记录请求基础信息
        String maskedAuthHeader = authHeader != null ? authHeader.substring(0, Math.min(20, authHeader.length())) + "..." : "NULL";
        log.info("[{}] ========== Request Started ==========", requestId);
        log.info("[{}] AuthHeader: {}", requestId, maskedAuthHeader);
        log.info("[{}] RequestBody: {}", requestId, requestBody);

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

        // 选择渠道（校验启用和健康状态）
        Channel channel;
        try {
            channel = channelService.getActiveChannelByModelAlias(modelAlias);
        } catch (org.ai.llmGateway.exception.ChannelNotFoundException e) {
            log.warn("[{}] Model not found: {}", requestId, modelAlias);
            return ResponseEntity.badRequest().body(createErrorResponse("invalid_request", "Model not found: " + modelAlias));
        } catch (IllegalStateException e) {
            log.warn("[{}] Channel unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createErrorResponse("channel_unavailable", e.getMessage()));
        }

        // 获取提供商
        Provider provider = providerService.getProvider(channel.getProviderId());
        if (provider == null) {
            log.warn("[{}] Provider not found: {}", requestId, channel.getProviderId());
            return ResponseEntity.status(500).body(createErrorResponse("internal_error", "Provider not found"));
        }

        // 校验提供商启用状态
        if (!provider.getEnabled()) {
            log.warn("[{}] Provider is disabled: providerId={}, providerName={}", 
                    requestId, provider.getId(), provider.getName());
            return ResponseEntity.status(403).body(createErrorResponse("provider_unavailable", 
                    "Provider '" + provider.getName() + "' is disabled"));
        }

        // 校验渠道关联的模型状态
        try {
            channelService.validateChannelModelStatus(channel, modelService);
        } catch (IllegalStateException e) {
            log.warn("[{}] Model unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createErrorResponse("model_unavailable", e.getMessage()));
        }

        // 检查是否为流式请求
        boolean isStream = requestBody.has("stream") && requestBody.get("stream").asBoolean();

        if (isStream) {
            // 流式响应
            log.info("[{}] Processing stream request", requestId);
            return handleStreamRequest(channel, provider, requestBody, apiKey, requestId, "openai");
        } else {
            // 非流式响应
            return handleNonStreamRequest(channel, provider, requestBody, apiKey, requestId, "openai", startTime);
        }
    }

    /**
     * 处理流式请求
     */
    private SseEmitter handleStreamRequest(Channel channel, Provider provider, JsonNode requestBody,
                                           ApiKey apiKey, String requestId, String protocol) {
        log.info("[{}] Calling LLM Stream: channelId={}, protocol={}, isStream=true", 
            channel.getId(), protocol);

        // 创建SSE发射器，设置超时时间为30分钟
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        // 创建流式日志收集器
        StreamLogCollector collector = new StreamLogCollector(objectMapper);

        // 创建初始日志记录
        RequestLog logEntry = new RequestLog();
        logEntry.setApiKeyId(apiKey.getId());
        logEntry.setChannelId(channel.getId());
        logEntry.setRequestHash(CryptoUtil.sha256Hash(requestBody.toString()));
        logEntry.setProtocolType(protocol);
        logEntry.setRequestBody(requestBody.toString());
        logEntry.setStatusCode(200); // 初始设置为成功，失败时会在onError中更新
        logEntry.setLatencyMs(0L); // 流式请求延迟在流结束时计算
        logEntry.setIsStreaming(true);
        logEntry.setCreatedAt(java.time.LocalDateTime.now());

        long startTime = System.currentTimeMillis();

        // 异步处理流式请求
        Flux<String> stream = llmProviderService.callLlmStream(channel, provider, requestBody, protocol);

        // 订阅流并写入SSE
        stream.subscribe(
            chunk -> {
                try {
                    // 收集响应数据
                    collector.appendChunk(chunk);

                    // 分割SSE事件（每个事件以"data: "开头，以"\n\n"结尾）
                    String[] events = chunk.split("(?=data: )");
                    for (String event : events) {
                        if (!event.trim().isEmpty()) {
                            // 发送SSE事件
                            emitter.send(SseEmitter.event().data(event.trim()).build());
                        }
                    }
                } catch (IOException e) {
                    log.error("[{}] Failed to send SSE event", requestId, e);
                    emitter.completeWithError(e);
                }
            },
            error -> {
                log.error("[{}] Stream error", requestId, error);
                
                // 更新日志记录错误信息
                logEntry.setStatusCode(500);
                logEntry.setErrorMessage(error.getMessage());
                logEntry.setLatencyMs(System.currentTimeMillis() - startTime);
                logEntry.setResponseBody(collector.getFullResponse());
                monitorService.logRequest(logEntry);
                
                try {
                    emitter.send(SseEmitter.event()
                        .data(createStreamError(protocol, error.getMessage()))
                        .build());
                } catch (IOException e) {
                    log.error("[{}] Failed to send error event", requestId, e);
                }
                emitter.completeWithError(error);
            },
            () -> {
                log.info("[{}] Stream completed", requestId);
                
                // 流成功完成，更新并保存日志
                logEntry.setStatusCode(200);
                logEntry.setLatencyMs(System.currentTimeMillis() - startTime);
                logEntry.setResponseBody(collector.getFullResponse());
                logEntry.setTokenCount(collector.extractTokenCount());
                monitorService.logRequest(logEntry);
                
                log.debug("[{}] Stream logged: chunks={}, responseLength={}, tokenCount={}",
                    requestId, collector.getChunkCount(), collector.getFullResponse().length(), logEntry.getTokenCount());
                
                emitter.complete();
            }
        );

        return emitter;
    }

    /**
     * 处理非流式请求
     */
    private ResponseEntity<?> handleNonStreamRequest(Channel channel, Provider provider, JsonNode requestBody,
                                                     ApiKey apiKey, String requestId, String protocol, long startTime) {
        log.info("[{}] Calling LLM: channelId={}, protocol={}, isStream=false", 
            channel.getId(), protocol);

        // 记录请求日志
        RequestLog logEntry = new RequestLog();
        logEntry.setApiKeyId(apiKey.getId());
        logEntry.setChannelId(channel.getId());
        logEntry.setRequestHash(CryptoUtil.sha256Hash(requestBody.toString()));
        logEntry.setProtocolType(protocol);
        logEntry.setRequestBody(requestBody.toString());
        logEntry.setStatusCode(200);
        logEntry.setLatencyMs(0L);
        logEntry.setCreatedAt(LocalDateTime.now());

        // 调用LLM提供商API
        LlmResponse llmResponse = llmProviderService.callLlm(channel, provider, requestBody, protocol);

        if (!llmResponse.isSuccess()) {
            log.error("[{}] LLM call failed: {}", requestId, llmResponse.getError());
            logEntry.setStatusCode(llmResponse.getStatusCode());
            logEntry.setErrorMessage(llmResponse.getError());
            // 保存响应体用于调试（即使失败也记录响应内容）
            logEntry.setResponseBody(truncateResponse(llmResponse.getResponse()));
            monitorService.logRequest(logEntry);
            return ResponseEntity.status(llmResponse.getStatusCode())
                    .body(createErrorResponse("api_error", llmResponse.getError()));
        }

        long endTime = System.currentTimeMillis();
        logEntry.setLatencyMs(endTime - startTime);
        logEntry.setTokenCount(llmResponse.getTokenCount());
        // 保存响应体用于审计和调试
        logEntry.setResponseBody(truncateResponse(llmResponse.getResponse()));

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
     * 创建流式错误响应
     */
    private String createStreamError(String protocol, String errorMessage) {
        if ("openai".equalsIgnoreCase(protocol)) {
            return "data: " + createErrorResponseJson("api_error", errorMessage) + "\n\n";
        } else {
            return "data: " + createAnthropicErrorResponseJson("api_error", errorMessage) + "\n\n";
        }
    }

    /**
     * 创建OpenAI格式错误响应JSON
     */
    private String createErrorResponseJson(String code, String message) {
        try {
            Map<String, Object> error = new HashMap<>();
            error.put("code", code);
            error.put("message", message);
            
            Map<String, Object> response = new HashMap<>();
            response.put("error", error);
            
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"error\":{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}}";
        }
    }

    /**
     * 创建Anthropic格式错误响应JSON
     */
    private String createAnthropicErrorResponseJson(String type, String message) {
        try {
            Map<String, Object> error = new HashMap<>();
            error.put("type", type);
            error.put("message", message);
            
            return objectMapper.writeValueAsString(error);
        } catch (Exception e) {
            return "{\"type\":\"" + type + "\",\"message\":\"" + message + "\"}";
        }
    }

    /**
     * POST /v1/messages - Anthropic Messages协议
     */
    @PostMapping("/v1/messages")
    public Object handleAnthropicMessages(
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

        // 选择渠道（校验启用和健康状态）
        Channel channel;
        try {
            channel = channelService.getActiveChannelByModelAlias(modelAlias);
        } catch (org.ai.llmGateway.exception.ChannelNotFoundException e) {
            log.warn("[{}] Model not found: {}", requestId, modelAlias);
            return ResponseEntity.badRequest().body(createAnthropicErrorResponse("invalid_request_error", "Model not found: " + modelAlias));
        } catch (IllegalStateException e) {
            log.warn("[{}] Channel unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createAnthropicErrorResponse("channel_unavailable", e.getMessage()));
        }

        // 获取提供商
        Provider provider = providerService.getProvider(channel.getProviderId());
        if (provider == null) {
            log.warn("[{}] Provider not found: {}", requestId, channel.getProviderId());
            return ResponseEntity.status(500).body(createAnthropicErrorResponse("internal_error", "Provider not found"));
        }

        // 校验提供商启用状态
        if (!provider.getEnabled()) {
            log.warn("[{}] Provider is disabled: providerId={}, providerName={}", 
                    requestId, provider.getId(), provider.getName());
            return ResponseEntity.status(403).body(createAnthropicErrorResponse("provider_unavailable", 
                    "Provider '" + provider.getName() + "' is disabled"));
        }

        // 校验渠道关联的模型状态
        try {
            channelService.validateChannelModelStatus(channel, modelService);
        } catch (IllegalStateException e) {
            log.warn("[{}] Model unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createAnthropicErrorResponse("model_unavailable", e.getMessage()));
        }

        // 检查是否为流式请求
        boolean isStream = requestBody.has("stream") && requestBody.get("stream").asBoolean();

        if (isStream) {
            // 流式响应
            log.info("[{}] Processing stream request", requestId);
            return handleStreamRequest(channel, provider, requestBody, apiKey, requestId, "anthropic");
        } else {
            // 非流式响应
            return handleNonStreamRequest(channel, provider, requestBody, apiKey, requestId, "anthropic", startTime);
        }
    }

    /**
     * POST /v1/responses - OpenAI Responses API协议
     */
    @PostMapping("/v1/responses")
    public Object handleOpenAIResponses(
            @RequestBody JsonNode requestBody,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();

        log.info("[{}] OpenAI Responses API request", requestId);
        log.info("[{}] RequestBody: {}", requestId, requestBody);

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

        // 选择渠道（校验启用和健康状态）
        Channel channel;
        try {
            channel = channelService.getActiveChannelByModelAlias(modelAlias);
        } catch (org.ai.llmGateway.exception.ChannelNotFoundException e) {
            log.warn("[{}] Model not found: {}", requestId, modelAlias);
            return ResponseEntity.badRequest().body(createErrorResponse("invalid_request", "Model not found: " + modelAlias));
        } catch (IllegalStateException e) {
            log.warn("[{}] Channel unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createErrorResponse("channel_unavailable", e.getMessage()));
        }

        // 获取提供商
        Provider provider = providerService.getProvider(channel.getProviderId());
        if (provider == null) {
            log.warn("[{}] Provider not found: {}", requestId, channel.getProviderId());
            return ResponseEntity.status(500).body(createErrorResponse("internal_error", "Provider not found"));
        }

        // 校验提供商启用状态
        if (!provider.getEnabled()) {
            log.warn("[{}] Provider is disabled: providerId={}, providerName={}", 
                    requestId, provider.getId(), provider.getName());
            return ResponseEntity.status(403).body(createErrorResponse("provider_unavailable", 
                    "Provider '" + provider.getName() + "' is disabled"));
        }

        // 检查提供商是否支持Responses API
        if (provider.getSupportsResponsesApi() == null || !provider.getSupportsResponsesApi()) {
            log.warn("[{}] Provider does not support Responses API: providerId={}", requestId, provider.getId());
            return ResponseEntity.status(400).body(createErrorResponse("unsupported_protocol", 
                    "Provider '" + provider.getName() + "' does not support Responses API"));
        }

        // 校验渠道关联的模型状态
        try {
            channelService.validateChannelModelStatus(channel, modelService);
        } catch (IllegalStateException e) {
            log.warn("[{}] Model unavailable: {}", requestId, e.getMessage());
            return ResponseEntity.status(403).body(createErrorResponse("model_unavailable", e.getMessage()));
        }

        // 检查是否为流式请求
        boolean isStream = requestBody.has("stream") && requestBody.get("stream").asBoolean();

        if (isStream) {
            // 流式响应
            log.info("[{}] Processing stream request", requestId);
            return handleStreamRequest(channel, provider, requestBody, apiKey, requestId, "responses");
        } else {
            // 非流式响应
            return handleNonStreamRequest(channel, provider, requestBody, apiKey, requestId, "responses", startTime);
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

    /**
     * 截断响应内容以避免数据库存储过大
     * 限制为1MB，与数据库TEXT字段匹配
     */
    private static final int MAX_RESPONSE_SIZE = 1024 * 1024; // 1MB

    private String truncateResponse(String response) {
        if (response == null) {
            return null;
        }
        if (response.length() <= MAX_RESPONSE_SIZE) {
            return response;
        }
        log.warn("Response size {} exceeds limit {}, truncating", 
                response.length(), MAX_RESPONSE_SIZE);
        return response.substring(0, MAX_RESPONSE_SIZE);
    }
}
