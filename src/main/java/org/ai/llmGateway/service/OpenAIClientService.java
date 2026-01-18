package org.ai.llmGateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.Duration;

/**
 * OpenAI API调用服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAIClientService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 调用OpenAI Chat Completions API
     */
    public JsonNode callChatCompletion(String apiKey, String baseUrl, JsonNode requestBody) {
        log.info("Calling OpenAI Chat Completions API");

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();

            // 同步调用（使用block）
            String response = webClient.post()
                    .uri("/v1/chat/completions")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(30));

            log.info("OpenAI API call successful");

            // 解析响应
            return objectMapper.readTree(response);

        } catch (Exception e) {
            log.error("OpenAI API call failed", e);
            throw new RuntimeException("OpenAI API call failed: " + e.getMessage(), e);
        }
    }

    /**
     * 流式调用OpenAI Chat Completions API
     */
    public Flux<String> callChatCompletionStream(String apiKey, String baseUrl, JsonNode requestBody) {
        log.info("Calling OpenAI Chat Completions API (stream)");

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();

            // 检查是否启用流式
            boolean streamEnabled = requestBody.has("stream") && requestBody.get("stream").asBoolean();

            if (!streamEnabled) {
                // 如果没有启用流式，转换为非流式调用
                JsonNode response = callChatCompletion(apiKey, baseUrl, requestBody);
                return Flux.just("data: " + response.toString() + "\n\n", "data: [DONE]\n\n");
            }

            return webClient.post()
                    .uri("/v1/chat/completions")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .map(chunk -> {
                        // 保留原始SSE格式
                        if (chunk != null && !chunk.trim().isEmpty()) {
                            return chunk;
                        }
                        return "";
                    })
                    .filter(chunk -> !chunk.isEmpty())
                    .doOnComplete(() -> log.info("OpenAI stream completed"))
                    .doOnError(error -> log.error("OpenAI stream error", error));

        } catch (Exception e) {
            log.error("OpenAI stream call failed", e);
            return Flux.error(new RuntimeException("OpenAI stream call failed: " + e.getMessage(), e));
        }
    }
}
