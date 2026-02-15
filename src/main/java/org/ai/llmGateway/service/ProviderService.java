package org.ai.llmGateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.exception.ProviderNotFoundException;
import org.ai.llmGateway.repository.ProviderRepository;
import org.ai.llmGateway.util.CryptoUtil;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 提供商服务
 * 管理OpenAI、Anthropic等LLM提供商的配置
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderRepository providerRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 创建提供商
     */
    @Transactional
    public ProviderResponse createProvider(CreateProviderRequest request) {
        log.info("Creating provider: {}", request.getName());

        // 检查名称是否已存在
        if (providerRepository.findByNameIgnoreCase(request.getName()) != null) {
            throw new IllegalArgumentException("Provider with name '" + request.getName() + "' already exists");
        }

        // 加密API密钥
        String encryptedKey = CryptoUtil.encrypt(request.getApiKey());

        Provider provider = new Provider();
        provider.setName(request.getName());
        provider.setProviderType(request.getProviderType());
        provider.setApiKeyEncrypted(encryptedKey);
        provider.setBaseUrl(request.getBaseUrl());
        provider.setEnabled(true);
        provider.setSupportsResponsesApi(request.getSupportsResponsesApi() != null ? request.getSupportsResponsesApi() : false);
        provider.setCreatedAt(LocalDateTime.now());
        provider.setUpdatedAt(LocalDateTime.now());

        provider = providerRepository.save(provider);
        log.info("Provider created successfully: id={}", provider.getId());

        return toResponse(provider);
    }

    /**
     * 获取所有提供商
     */
    public List<ProviderResponse> getAllProviders() {
        return providerRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * 获取启用的提供商
     */
    public List<ProviderResponse> getEnabledProviders() {
        return providerRepository.findByEnabledTrue().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取提供商
     */
    public Provider getProvider(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + id));
    }

    /**
     * 根据ID获取提供商响应DTO
     */
    public ProviderResponse getProviderById(Long id) {
        Provider provider = getProvider(id);
        return toResponse(provider);
    }

    /**
     * 根据名称获取提供商
     */
    public Provider getProviderByName(String name) {
        return providerRepository.findByNameIgnoreCase(name);
    }

    /**
     * 根据ID获取提供商实体
     */
    public Provider getProviderByNameId(Long id) {
        return providerRepository.findById(id).orElse(null);
    }

    /**
     * 测试提供商连接
     */
    public TestConnectionResponse testConnection(Long id) {
        log.info("Testing connection for provider: id={}", id);

        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + id));

        // 解密API密钥
        String apiKey = CryptoUtil.decrypt(provider.getApiKeyEncrypted());

        long startTime = System.currentTimeMillis();
        try {
            if ("openai".equalsIgnoreCase(provider.getProviderType())) {
                testOpenAIConnection(apiKey, provider.getBaseUrl());
            } else if ("anthropic".equalsIgnoreCase(provider.getProviderType())) {
                testAnthropicConnection(apiKey, provider.getBaseUrl());
            } else {
                throw new IllegalArgumentException("Unsupported provider type: " + provider.getProviderType());
            }

            long latency = System.currentTimeMillis() - startTime;
            log.info("Connection test successful: latency={}ms", latency);

            return TestConnectionResponse.builder()
                    .success(true)
                    .latencyMs(latency)
                    .message("Connection successful")
                    .build();

        } catch (Exception e) {
            long latency = System.currentTimeMillis() - startTime;
            log.error("Connection test failed: {}", e.getMessage());

            return TestConnectionResponse.builder()
                    .success(false)
                    .latencyMs(latency)
                    .message("Connection failed")
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * 测试OpenAI连接
     * 通过调用 /v1/models API 验证密钥有效性
     */
    private void testOpenAIConnection(String apiKey, String baseUrl) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(apiKey);
            
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            String url = baseUrl + "/v1/models";
            
            log.info("Testing OpenAI connection to: {}", url);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                String.class
            );
            
            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("OpenAI connection test successful: status={}", response.getStatusCode());
            } else {
                throw new RuntimeException("Unexpected status code: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("OpenAI connection test failed", e);
            throw new RuntimeException("OpenAI connection failed: " + e.getMessage(), e);
        }
    }

    /**
     * 测试Anthropic连接
     * 通过发送最短测试消息验证密钥有效性
     */
    private void testAnthropicConnection(String apiKey, String baseUrl) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", "2023-06-01");
            
            // 构建最短测试消息
            String testRequestBody = "{\"model\":\"claude-3-5-haiku-20241022\",\"max_tokens\":1,\"messages\":[{\"role\":\"user\",\"content\":\"Hi\"}]}";
            
            HttpEntity<String> entity = new HttpEntity<>(testRequestBody, headers);
            String url = baseUrl + "/v1/messages";
            
            log.info("Testing Anthropic connection to: {}", url);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
            );
            
            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Anthropic connection test successful: status={}", response.getStatusCode());
            } else {
                throw new RuntimeException("Unexpected status code: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Anthropic connection test failed", e);
            throw new RuntimeException("Anthropic connection failed: " + e.getMessage(), e);
        }
    }

    /**
     * 删除提供商
     */
    @Transactional
    public void deleteProvider(Long id) {
        if (!providerRepository.existsById(id)) {
            throw new ProviderNotFoundException("Provider not found with id: " + id);
        }
        providerRepository.deleteById(id);
        log.info("Provider deleted: id={}", id);
    }

    /**
     * 获取解密后的API密钥（内部使用）
     */
    public String getDecryptedApiKey(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + providerId));
        return CryptoUtil.decrypt(provider.getApiKeyEncrypted());
    }

    /**
     * 转换为响应DTO
     */
    private ProviderResponse toResponse(Provider provider) {
        return ProviderResponse.builder()
                .id(provider.getId())
                .name(provider.getName())
                .providerType(provider.getProviderType())
                .baseUrl(provider.getBaseUrl())
                .enabled(provider.getEnabled())
                .supportsResponsesApi(provider.getSupportsResponsesApi())
                .createdAt(provider.getCreatedAt())
                .updatedAt(provider.getUpdatedAt())
                .build();
    }

    /**
     * 更新提供商
     */
    @Transactional
    public ProviderResponse updateProvider(Long id, UpdateProviderRequest request) {
        log.info("Updating provider: id={}", id);

        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + id));

        // 更新 baseUrl
        if (request.getBaseUrl() != null && !request.getBaseUrl().isEmpty()) {
            provider.setBaseUrl(request.getBaseUrl());
        }

        // 更新 apiKey（如果提供则重新加密）
        if (request.getApiKey() != null && !request.getApiKey().isEmpty()) {
            String encryptedKey = CryptoUtil.encrypt(request.getApiKey());
            provider.setApiKeyEncrypted(encryptedKey);
        }

        // 更新 supportsResponsesApi
        if (request.getSupportsResponsesApi() != null) {
            provider.setSupportsResponsesApi(request.getSupportsResponsesApi());
        }

        provider.setUpdatedAt(LocalDateTime.now());
        provider = providerRepository.save(provider);

        log.info("Provider updated successfully: id={}", id);
        return toResponse(provider);
    }

    /**
     * 更新提供商启用状态
     */
    @Transactional
    public ProviderResponse updateProviderStatus(Long id, Boolean enabled) {
        log.info("Updating provider status: id={}, enabled={}", id, enabled);
        
        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + id));
        
        provider.setEnabled(enabled);
        provider.setUpdatedAt(LocalDateTime.now());
        
        provider = providerRepository.save(provider);
        log.info("Provider status updated: id={}, enabled={}", id, enabled);
        
        return toResponse(provider);
    }
}
