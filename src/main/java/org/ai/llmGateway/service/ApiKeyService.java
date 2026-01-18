package org.ai.llmGateway.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.entity.RequestLog;
import org.ai.llmGateway.exception.ApiKeyNotFoundException;
import org.ai.llmGateway.exception.UnauthorizedException;
import org.ai.llmGateway.repository.ApiKeyRepository;
import org.ai.llmGateway.repository.RequestLogRepository;
import org.ai.llmGateway.util.CryptoUtil;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * API密钥服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final RequestLogRepository requestLogRepository;

    /**
     * 创建API密钥
     */
    @Transactional
    public ApiKeyResponse createApiKey(CreateApiKeyRequest request) {
        log.info("Creating API key: {}", request.getName());

        // 生成密钥
        String fullKey = CryptoUtil.generateApiKey();
        String keyHash = CryptoUtil.sha256Hash(fullKey);

        ApiKey apiKey = new ApiKey();
        apiKey.setKeyHash(keyHash);
        apiKey.setName(request.getName());
        apiKey.setEnabled(true);
        apiKey.setRateLimitRpm(request.getRateLimitRpm() != null ? request.getRateLimitRpm() : 1000);
        apiKey.setRateLimitRpd(request.getRateLimitRpd() != null ? request.getRateLimitRpd() : 10000);
        apiKey.setCreatedAt(LocalDateTime.now());
        apiKey.setUpdatedAt(LocalDateTime.now());

        apiKey = apiKeyRepository.save(apiKey);
        log.info("API key created successfully: id={}", apiKey.getId());

        return ApiKeyResponse.builder()
                .id(apiKey.getId())
                .keyPrefix(fullKey.substring(0, 8) + "...")
                .fullKey(fullKey)  // 仅创建时返回完整密钥
                .name(apiKey.getName())
                .enabled(apiKey.getEnabled())
                .rateLimitRpm(apiKey.getRateLimitRpm())
                .rateLimitRpd(apiKey.getRateLimitRpd())
                .createdAt(apiKey.getCreatedAt())
                .updatedAt(apiKey.getUpdatedAt())
                .build();
    }

    /**
     * 获取所有API密钥
     */
    public List<ApiKeyResponse> getAllApiKeys() {
        return apiKeyRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取API密钥（使用统计）
     */
    public ApiKeyResponse getApiKeyWithStats(Long id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        // 获取今日统计
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        
        Long todayRequests = requestLogRepository.countByApiKeyAndTime(id, startOfDay, endOfDay);
        Long todayTokens = requestLogRepository.sumTokensByApiKeyAndTime(id, startOfDay, endOfDay);

        ApiKeyResponse response = toResponse(apiKey);
        response.setTodayRequestCount(todayRequests);
        response.setTodayTokenCount(todayTokens);

        return response;
    }

    /**
     * 验证API密钥并返回实体
     */
    @Cacheable(value = "apiKey", key = "#keyHash")
    public ApiKey validateApiKey(String keyHash) {
        ApiKey apiKey = apiKeyRepository.findByKeyHash(keyHash).orElse(null);

        if (apiKey == null) {
            log.warn("Invalid API key hash attempted");
            return null;
        }

        if (!apiKey.getEnabled()) {
            log.warn("API key is disabled: id={}", apiKey.getId());
            return null;
        }

        return apiKey;
    }

    /**
     * 从Authorization头中提取并验证API密钥
     */
    public ApiKey authenticate(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Missing or invalid Authorization header");
        }

        String apiKey = authHeader.substring(7);  // Remove "Bearer "
        String keyHash = CryptoUtil.sha256Hash(apiKey);

        ApiKey validatedKey = validateApiKey(keyHash);

        if (validatedKey == null) {
            throw new UnauthorizedException("Invalid API key");
        }

        return validatedKey;
    }

    /**
     * 启用/禁用API密钥
     */
    @Transactional
    public ApiKeyResponse toggleApiKey(Long id, Boolean enabled) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        apiKey.setEnabled(enabled);
        apiKey.setUpdatedAt(LocalDateTime.now());

        apiKey = apiKeyRepository.save(apiKey);

        log.info("API key {}ed: id={}", enabled ? "enabl" : "disabl", id);

        return toResponse(apiKey);
    }

    /**
     * 删除API密钥
     */
    @Transactional
    public void deleteApiKey(Long id) {
        if (!apiKeyRepository.existsById(id)) {
            throw new ApiKeyNotFoundException("API key not found with id: " + id);
        }
        apiKeyRepository.deleteById(id);
        log.info("API key deleted: id={}", id);
    }

    /**
     * 转换为响应DTO
     */
    private ApiKeyResponse toResponse(ApiKey apiKey) {
        String keyPrefix = "";
        // 注意：正常情况下我们只有hash，无法还原前缀
        // 这里简化处理：返回固定格式
        
        return ApiKeyResponse.builder()
                .id(apiKey.getId())
                .keyPrefix(keyPrefix)
                .name(apiKey.getName())
                .enabled(apiKey.getEnabled())
                .rateLimitRpm(apiKey.getRateLimitRpm())
                .rateLimitRpd(apiKey.getRateLimitRpd())
                .createdAt(apiKey.getCreatedAt())
                .updatedAt(apiKey.getUpdatedAt())
                .build();
    }
}
