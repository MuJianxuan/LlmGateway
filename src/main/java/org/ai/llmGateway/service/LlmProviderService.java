package org.ai.llmGateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.util.CryptoUtil;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * LLM提供商调用服务
 * 使用RestTemplate调用OpenAI和Anthropic的API
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmProviderService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 使用指定渠道调用LLM
     */
    public LlmResponse callLlm(Channel channel, Provider provider, JsonNode request, String targetProtocol) {
        try {
            String model = request.has("model") ? request.get("model").asText() : channel.getModelName();

            log.info("Calling LLM: providerId={}, model={}, protocol={}",
                channel.getProviderId(), model, targetProtocol);

            // 根据提供商类型调用
            if ("openai".equalsIgnoreCase(provider.getProviderType())) {
                return callOpenAI(provider, request);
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
            log.error("Anthropic API call failed", e);
            return new LlmResponse(false, e.getMessage(), 500, null);
        }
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
