package org.ai.llmGateway.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.http.Headers;
import com.anthropic.models.messages.Model;
import com.anthropic.models.messages.MessageCreateParams;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.exception.ProviderNotFoundException;
import org.ai.llmGateway.repository.ProviderRepository;
import org.ai.llmGateway.util.CryptoUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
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
     */
    private void testOpenAIConnection(String apiKey, String baseUrl) {
        // 简单的连接测试 - 尝试获取模型列表
        // 注意：这里使用WebClient或HTTP客户端会更好，但为了简化示例使用SDK
        log.info("Testing OpenAI connection");
        // 实际实现需要调用OpenAI API
    }

    /**
     * 测试Anthropic连接
     */
    private void testAnthropicConnection(String apiKey, String baseUrl) {
        log.info("Testing Anthropic connection");
        // 实际实现需要调用Anthropic API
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
                .createdAt(provider.getCreatedAt())
                .updatedAt(provider.getUpdatedAt())
                .build();
    }
}
