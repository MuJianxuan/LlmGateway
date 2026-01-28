package org.ai.llmGateway.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 流式响应日志收集器
 * 收集流式响应数据并提取统计信息（token数、状态码等）
 */
@Slf4j
@Component
public class StreamLogCollector {

    private final ObjectMapper objectMapper;
    private final StringBuilder responseBuilder = new StringBuilder();
    private final AtomicReference<String> lastUsageEvent = new AtomicReference<>();
    private final AtomicInteger chunkCount = new AtomicInteger(0);
    private static final int MAX_RESPONSE_SIZE = 10 * 1024 * 1024; // 10MB限制

    public StreamLogCollector(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 追加响应块
     */
    public void appendChunk(String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }

        // 检查大小限制
        if (responseBuilder.length() + chunk.length() > MAX_RESPONSE_SIZE) {
            log.warn("Response size exceeds limit, truncating. Current size: {}", responseBuilder.length());
            return;
        }

        responseBuilder.append(chunk);
        chunkCount.incrementAndGet();

        // 保存包含usage信息的事件（通常在最后一个块中）
        if (chunk.contains("\"usage\"") || chunk.contains("\"output_tokens\"")) {
            lastUsageEvent.set(chunk);
        }
    }

    /**
     * 获取完整的响应体
     */
    public String getFullResponse() {
        return responseBuilder.toString();
    }

    /**
     * 从响应中提取token数
     * 支持OpenAI和Anthropic两种格式
     */
    public Integer extractTokenCount() {
        String usageEvent = lastUsageEvent.get();
        if (usageEvent == null) {
            return null;
        }

        try {
            // 解析SSE事件格式
            String jsonStr = extractJsonFromSSE(usageEvent);
            if (jsonStr == null) {
                return null;
            }

            JsonNode json = objectMapper.readTree(jsonStr);

            // OpenAI格式: {"usage": {"total_tokens": 100}}
            if (json.has("usage")) {
                JsonNode usage = json.get("usage");
                if (usage.has("total_tokens")) {
                    return usage.get("total_tokens").asInt();
                }
            }

            // Anthropic格式: {"usage": {"output_tokens": 50}}
            if (json.has("usage")) {
                JsonNode usage = json.get("usage");
                int inputTokens = usage.has("input_tokens") ? usage.get("input_tokens").asInt() : 0;
                int outputTokens = usage.has("output_tokens") ? usage.get("output_tokens").asInt() : 0;
                return inputTokens + outputTokens;
            }

        } catch (Exception e) {
            log.debug("Failed to extract token count from usage event", e);
        }

        return null;
    }

    /**
     * 从SSE事件中提取JSON字符串
     * SSE格式: data: {...}\n\n
     */
    private String extractJsonFromSSE(String sseEvent) {
        if (sseEvent == null || !sseEvent.startsWith("data: ")) {
            return null;
        }

        String jsonStr = sseEvent.substring(6).trim();
        if ("[DONE]".equals(jsonStr)) {
            return null;
        }

        return jsonStr;
    }

    /**
     * 获取收集的块数量
     */
    public int getChunkCount() {
        return chunkCount.get();
    }

    /**
     * 检查是否为空
     */
    public boolean isEmpty() {
        return responseBuilder.length() == 0;
    }

    /**
     * 重置收集器（用于对象池复用，可选）
     */
    public void reset() {
        responseBuilder.setLength(0);
        lastUsageEvent.set(null);
        chunkCount.set(0);
    }
}
