package org.ai.llmGateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.util.CryptoUtil;
import org.ai.llmGateway.dto.ProviderModel;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * LLM提供商调用服务
 * 使用RestTemplate调用OpenAI和Anthropic的API
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmProviderService {

    private final RestTemplate restTemplate;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 使用指定渠道调用LLM（非流式）
     */
    public LlmResponse callLlm(Channel channel, Provider provider, JsonNode request, String targetProtocol) {
        try {
            String model = request.has("model") ? request.get("model").asText() : channel.getModelName();

            log.info("Calling LLM: providerId={}, model={}, protocol={}",
                channel.getProviderId(), model, targetProtocol);

            // 根据提供商类型调用
            if ("openai".equalsIgnoreCase(provider.getProviderType())) {
                // 根据目标协议选择端点
                if ("responses".equalsIgnoreCase(targetProtocol)) {
                    return callOpenAIResponses(provider, request);
                } else {
                    return callOpenAI(provider, request);
                }
            } else if ("anthropic".equalsIgnoreCase(provider.getProviderType())) {
                return callAnthropic(provider, request);
            } else {
                throw new IllegalArgumentException("Unsupported provider type: " + provider.getProviderType());
            }

        } catch (Exception e) {
            log.error("Failed to call LLM", e);
            return new LlmResponse(false, e.getMessage(), 500, null);
        }
    }

    /**
     * 使用指定渠道调用LLM（流式）
     */
    public Flux<String> callLlmStream(Channel channel, Provider provider, JsonNode request, String targetProtocol) {
        try {
            String model = request.has("model") ? request.get("model").asText() : channel.getModelName();

            log.info("Calling LLM stream: providerId={}, model={}, protocol={}",
                channel.getProviderId(), model, targetProtocol);

            // 根据提供商类型调用
            if ("openai".equalsIgnoreCase(provider.getProviderType())) {
                // 根据目标协议选择端点
                if ("responses".equalsIgnoreCase(targetProtocol)) {
                    return callOpenAIResponsesStream(provider, request);
                } else {
                    return callOpenAIStream(provider, request);
                }
            } else if ("anthropic".equalsIgnoreCase(provider.getProviderType())) {
                return callAnthropicStream(provider, request);
            } else {
                throw new IllegalArgumentException("Unsupported provider type: " + provider.getProviderType());
            }

        } catch (Exception e) {
            log.error("Failed to call LLM stream", e);
            return Flux.error(new RuntimeException("Failed to call LLM stream: " + e.getMessage(), e));
        }
    }

    /**
     * 调用OpenAI API
     */
    private LlmResponse callOpenAI(Provider provider, JsonNode request) {
        try {
            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // 构建请求体
            String requestBody = objectMapper.writeValueAsString(request);

            // 发送请求
            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            String url = baseUrl + "/v1/chat/completions";

            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
            );

            // 提取token数
            Integer tokenCount = null;
            String responseBody = response.getBody();
            if (responseBody != null) {
                JsonNode json = objectMapper.readTree(responseBody);
                if (json.has("usage") && json.get("usage").has("total_tokens")) {
                    tokenCount = json.get("usage").get("total_tokens").asInt();
                }
            }

            return new LlmResponse(true, responseBody, response.getStatusCode().value(), tokenCount);

        } catch (Exception e) {
            log.error("OpenAI API call failed", e);
            return new LlmResponse(false, e.getMessage(), 500, null);
        }
    }

    /**
     * 调用OpenAI API（流式）
     */
    private Flux<String> callOpenAIStream(Provider provider, JsonNode request) {
        try {
            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            log.info("Calling OpenAI API (stream): {}", baseUrl);

            WebClient webClient = webClientBuilder
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();

            return webClient.post()
                    .uri("/v1/chat/completions")
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(
                        status -> !status.is2xxSuccessful(),
                        clientResponse -> {
                            return clientResponse.bodyToMono(String.class)
                                .defaultIfEmpty("No response body")
                                .map(body -> {
                                    log.error("OpenAI API error response: status={}, body={}", 
                                        clientResponse.statusCode(), body);
                                    return new RuntimeException(
                                        String.format("OpenAI API error: %d - %s", 
                                            clientResponse.statusCode().value(), body)
                                    );
                                });
                        }
                    )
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
                    .doOnError(error -> {
                        if (error instanceof WebClientResponseException webClientEx) {
                            log.error("OpenAI stream error: status={}, body={}", 
                                webClientEx.getStatusCode(), webClientEx.getResponseBodyAsString());
                        } else {
                            log.error("OpenAI stream error", error);
                        }
                    });

        } catch (Exception e) {
            log.error("OpenAI stream call failed", e);
            return Flux.error(new RuntimeException("OpenAI stream call failed: " + e.getMessage(), e));
        }
    }

    /**
     * 调用OpenAI Responses API (非流式)
     */
    private LlmResponse callOpenAIResponses(Provider provider, JsonNode request) {
        try {
            // 检查提供商是否支持Responses API
            if (provider.getSupportsResponsesApi() == null || !provider.getSupportsResponsesApi()) {
                log.warn("Provider does not support Responses API: providerId={}", provider.getId());
                return new LlmResponse(false, "Provider does not support Responses API", 400, null);
            }

            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // 构建请求体
            String requestBody = objectMapper.writeValueAsString(request);

            // 发送请求到 /v1/responses
            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            String url = baseUrl + "/v1/responses";

            log.info("Calling OpenAI Responses API: {}", url);

            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
            );

            // 提取token数
            Integer tokenCount = null;
            String responseBody = response.getBody();
            if (responseBody != null) {
                JsonNode json = objectMapper.readTree(responseBody);
                if (json.has("usage") && json.get("usage").has("total_tokens")) {
                    tokenCount = json.get("usage").get("total_tokens").asInt();
                }
            }

            return new LlmResponse(true, responseBody, response.getStatusCode().value(), tokenCount);

        } catch (Exception e) {
            log.error("OpenAI Responses API call failed", e);
            return new LlmResponse(false, e.getMessage(), 500, null);
        }
    }

    /**
     * 调用OpenAI Responses API (流式)
     */
    private Flux<String> callOpenAIResponsesStream(Provider provider, JsonNode request) {
        try {
            // 检查提供商是否支持Responses API
            if (provider.getSupportsResponsesApi() == null || !provider.getSupportsResponsesApi()) {
                log.warn("Provider does not support Responses API: providerId={}", provider.getId());
                return Flux.error(new RuntimeException("Provider does not support Responses API"));
            }

            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            log.info("Calling OpenAI Responses API (stream): {}", baseUrl);

            WebClient webClient = webClientBuilder
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();

            return webClient.post()
                    .uri("/v1/responses")
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(
                        status -> !status.is2xxSuccessful(),
                        clientResponse -> {
                            return clientResponse.bodyToMono(String.class)
                                .defaultIfEmpty("No response body")
                                .map(body -> {
                                    log.error("OpenAI Responses API error response: status={}, body={}", 
                                        clientResponse.statusCode(), body);
                                    return new RuntimeException(
                                        String.format("OpenAI Responses API error: %d - %s", 
                                            clientResponse.statusCode().value(), body)
                                    );
                                });
                        }
                    )
                    .bodyToFlux(String.class)
                    .map(chunk -> {
                        // 保留原始SSE格式
                        if (chunk != null && !chunk.trim().isEmpty()) {
                            return chunk;
                        }
                        return "";
                    })
                    .filter(chunk -> !chunk.isEmpty())
                    .doOnComplete(() -> log.info("OpenAI Responses stream completed"))
                    .doOnError(error -> {
                        if (error instanceof WebClientResponseException webClientEx) {
                            log.error("OpenAI Responses stream error: status={}, body={}", 
                                webClientEx.getStatusCode(), webClientEx.getResponseBodyAsString());
                        } else {
                            log.error("OpenAI Responses stream error", error);
                        }
                    });

        } catch (Exception e) {
            log.error("OpenAI Responses stream call failed", e);
            return Flux.error(new RuntimeException("OpenAI Responses stream call failed: " + e.getMessage(), e));
        }
    }

    /**
     * 调用Anthropic API
     */
    private LlmResponse callAnthropic(Provider provider, JsonNode request) {
        try {
            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", "2023-06-01");

            // 构建请求体
            String requestBody = objectMapper.writeValueAsString(request);

            // 发送请求
            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            String url = baseUrl + "/v1/messages";

            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
            );

            // 提取token数
            Integer tokenCount = null;
            String responseBody = response.getBody();
            if (responseBody != null) {
                JsonNode json = objectMapper.readTree(responseBody);
                if (json.has("usage") && json.get("usage").has("total_tokens")) {
                    tokenCount = json.get("usage").get("total_tokens").asInt();
                }
            }

            return new LlmResponse(true, responseBody, response.getStatusCode().value(), tokenCount);

        } catch (Exception e) {
        return new LlmResponse(false, e.getMessage(), 500, null);
        }
    }

    /**
     * 调用Anthropic API（流式）
     */
    private Flux<String> callAnthropicStream(Provider provider, JsonNode request) {
        try {
            String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
            String baseUrl = provider.getBaseUrl();

            log.info("Calling Anthropic API (stream): {}", baseUrl);

            WebClient webClient = webClientBuilder
                    .baseUrl(baseUrl)
                    .defaultHeader("x-api-key", apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .defaultHeader("anthropic-version", "2023-06-01")
                    .build();

            return webClient.post()
                    .uri("/v1/messages")
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(
                        status -> !status.is2xxSuccessful(),
                        clientResponse -> {
                            return clientResponse.bodyToMono(String.class)
                                .defaultIfEmpty("No response body")
                                .map(body -> {
                                    log.error("Anthropic API error response: status={}, body={}", 
                                        clientResponse.statusCode(), body);
                                    return new RuntimeException(
                                        String.format("Anthropic API error: %d - %s", 
                                            clientResponse.statusCode().value(), body)
                                    );
                                });
                        }
                    )
                    .bodyToFlux(String.class)
                    .map(chunk -> {
                        // 保留原始SSE格式
                        if (chunk != null && !chunk.trim().isEmpty()) {
                            return chunk;
                        }
                        return "";
                    })
                    .filter(chunk -> !chunk.isEmpty())
                    .doOnComplete(() -> log.info("Anthropic stream completed"))
                    .doOnError(error -> {
                        if (error instanceof WebClientResponseException webClientEx) {
                            log.error("Anthropic stream error: status={}, body={}", 
                                webClientEx.getStatusCode(), webClientEx.getResponseBodyAsString());
                        } else {
                            log.error("Anthropic stream error", error);
                        }
                    });

        } catch (Exception e) {
            log.error("Anthropic stream call failed", e);
            return Flux.error(new RuntimeException("Anthropic stream call failed: " + e.getMessage(), e));
        }
    }

    /**
     * 从提供商获取可用模型列表
     */
    public java.util.List<ProviderModel> fetchModels(Provider provider) {
        String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());
        
        if ("openai".equalsIgnoreCase(provider.getProviderType())) {
            return fetchOpenAIModels(apiKey, provider.getBaseUrl());
        } else if ("anthropic".equalsIgnoreCase(provider.getProviderType())) {
            return fetchAnthropicModels(apiKey, provider.getBaseUrl());
        } else {
            throw new IllegalArgumentException("Unsupported provider type: " + provider.getProviderType());
        }
    }

    /**
     * 从 OpenAI API 获取模型列表
     */
    private java.util.List<ProviderModel> fetchOpenAIModels(String apiKey, String baseUrl) {
        try {
            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(apiKey);

            // 发送请求
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            String url = baseUrl + "/v1/models";

            log.info("Fetching OpenAI models from: {}", url);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                String.class
            );

            java.util.List<ProviderModel> models = new java.util.ArrayList<>();
            String responseBody = response.getBody();
            if (responseBody != null) {
                JsonNode json = objectMapper.readTree(responseBody);
                if (json.has("data")) {
                    JsonNode data = json.get("data");
                    for (JsonNode modelNode : data) {
                        String modelId = modelNode.get("id").asText();
                        models.add(ProviderModel.builder()
                            .id(modelId)
                            .displayName(formatOpenAIModelName(modelId))
                            .contextLength(getOpenAIContextLength(modelId))
                            .description("OpenAI Model: " + modelId)
                            .build());
                    }
                }
            }

            log.info("Fetched {} OpenAI models", models.size());
            return models;

        } catch (Exception e) {
            log.error("Failed to fetch OpenAI models", e);
            throw new RuntimeException("Failed to fetch models from OpenAI: " + e.getMessage(), e);
        }
    }

    /**
     * 从 Anthropic 获取模型列表（硬编码）
     * 注意：Anthropic 不提供模型列表API
     */
    private java.util.List<ProviderModel> fetchAnthropicModels(String apiKey, String baseUrl) {
        // Anthropic 模型列表（硬编码，定期更新）
        return java.util.List.of(
            ProviderModel.builder()
                .id("claude-3-5-sonnet-20241022")
                .displayName("Claude 3.5 Sonnet")
                .contextLength(200000)
                .description("Most capable model for complex tasks")
                .build(),
            ProviderModel.builder()
                .id("claude-3-5-haiku-20241022")
                .displayName("Claude 3.5 Haiku")
                .contextLength(200000)
                .description("Fastest model for simple tasks")
                .build(),
            ProviderModel.builder()
                .id("claude-3-opus-20240229")
                .displayName("Claude 3 Opus")
                .contextLength(200000)
                .description("Previous generation flagship model")
                .build()
        );
    }

    /**
     * 格式化 OpenAI 模型名称
     */
    private String formatOpenAIModelName(String modelId) {
        return switch (modelId) {
            case "gpt-4o" -> "GPT-4o";
            case "gpt-4o-mini" -> "GPT-4o Mini";
            case "gpt-4-turbo" -> "GPT-4 Turbo";
            case "gpt-4" -> "GPT-4";
            case "gpt-3.5-turbo" -> "GPT-3.5 Turbo";
            default -> modelId;
        };
    }

    /**
     * 获取 OpenAI 模型上下文长度
     */
    private Integer getOpenAIContextLength(String modelId) {
        return switch (modelId) {
            case "gpt-4o", "gpt-4o-mini", "gpt-4-turbo" -> 128000;
            case "gpt-4" -> 8192;
            case "gpt-3.5-turbo" -> 16385;
            default -> 4096;
        };
    }

    /**
     * LLM响应
     */
    public static class LlmResponse {
        private final boolean success;
        private final String response;
        private final int statusCode;
        private final Integer tokenCount;

        public LlmResponse(boolean success, String response, int statusCode, Integer tokenCount) {
            this.success = success;
            this.response = response;
            this.statusCode = statusCode;
            this.tokenCount = tokenCount;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getResponse() {
            return response;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public Integer getTokenCount() {
            return tokenCount;
        }

        public String getError() {
            return success ? null : response;
        }
    }
}
