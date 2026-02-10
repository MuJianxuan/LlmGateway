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

        // 加密存储
        String encryptedKey = CryptoUtil.encryptApiKey(fullKey);

        ApiKey apiKey = new ApiKey();
        apiKey.setKeyEncrypted(encryptedKey);
        apiKey.setKeyHash(null);  // 新创建的加密密钥不需要keyHash
        apiKey.setIsLegacy(false);  // 标记为新式加密密钥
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
                .keyPrefix(extractKeyPrefix(fullKey))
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
        // 首先检查所有密钥，包括加密和未加密的
        List<ApiKey> allKeys = apiKeyRepository.findAll();
        
        for (ApiKey apiKey : allKeys) {
            if (!apiKey.getEnabled()) {
                continue; // 跳过禁用的密钥
            }
            
            if (apiKey.isEncrypted()) {
                // 新式加密密钥：解密后比对哈希
                try {
                    String decryptedKey = CryptoUtil.decryptApiKey(apiKey.getKeyEncrypted());
                    String decryptedHash = CryptoUtil.sha256Hash(decryptedKey);
                    if (decryptedHash.equals(keyHash)) {
                        return apiKey;
                    }
                } catch (Exception e) {
                    log.warn("Failed to decrypt API key: id={}", apiKey.getId(), e);
                }
            } else {
                // Legacy哈希密钥：直接比对
                if (apiKey.getKeyHash() != null && apiKey.getKeyHash().equals(keyHash)) {
                    return apiKey;
                }
            }
        }

        log.warn("Invalid API key hash attempted");
        return null;
    }

    /**
     * 从Authorization头中提取并验证API密钥
     */
    public ApiKey authenticate(String authHeader) {
        // 记录认证请求（脱敏authHeader）
        String maskedAuth = authHeader != null ? authHeader.substring(0, Math.min(20, authHeader.length())) : "NULL";
        log.info("[AUTH] Authentication request: authHeader={}", maskedAuth);
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("[AUTH] Authentication FAILED: Missing or invalid Authorization header");
            throw new UnauthorizedException("Missing or invalid Authorization header");
        }

        String apiKey = authHeader.substring(7);  // Remove "Bearer "
        String keyHash = CryptoUtil.sha256Hash(apiKey);

        ApiKey validatedKey = validateApiKey(keyHash);

        if (validatedKey == null) {
            log.error("[AUTH] Authentication FAILED: Invalid API key (hash not found)");
            throw new UnauthorizedException("Invalid API key");
        }
        
        log.info("[AUTH] Authentication SUCCESS: apiKeyId={}, name={}, enabled={}", 
            validatedKey.getId(), validatedKey.getName(), validatedKey.getEnabled());

        return validatedKey;
    }

    /**
     * 启用/禁用API密钥
     */
    @Transactional
    public ApiKeyResponse toggleApiKey(Long id, Boolean enabled) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        // 如果没有提供enabled参数，则切换当前状态
        Boolean newEnabled = enabled;
        if (newEnabled == null) {
            newEnabled = !apiKey.getEnabled();
        }
        
        apiKey.setEnabled(newEnabled);
        apiKey.setUpdatedAt(LocalDateTime.now());

        apiKey = apiKeyRepository.save(apiKey);

        log.info("API key {}ed: id={}", newEnabled ? "enabl" : "disabl", id);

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

    // ==================== 新增方法 ====================

    /**
     * 更新API密钥
     */
    @Transactional
    public ApiKeyResponse updateApiKey(Long id, UpdateApiKeyRequest request) {
        log.info("Updating API key: id={}, name={}", id, request.getName());

        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        // 更新字段
        apiKey.setName(request.getName());
        if (request.getRateLimitRpm() != null) {
            apiKey.setRateLimitRpm(request.getRateLimitRpm());
        }
        if (request.getRateLimitRpd() != null) {
            apiKey.setRateLimitRpd(request.getRateLimitRpd());
        }
        if (request.getEnabled() != null) {
            apiKey.setEnabled(request.getEnabled());
        }
        apiKey.setUpdatedAt(LocalDateTime.now());

        apiKey = apiKeyRepository.save(apiKey);
        log.info("API key updated successfully: id={}", id);

        return toResponse(apiKey);
    }

    /**
     * 查看完整密钥
     */
    public RevealApiKeyResponse revealApiKey(Long id) {
        log.info("Revealing API key: id={}", id);

        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        if (apiKey.isEncrypted()) {
            // 新式加密密钥：解密
            try {
                String fullKey = CryptoUtil.decryptApiKey(apiKey.getKeyEncrypted());
                return RevealApiKeyResponse.builder()
                        .id(apiKey.getId())
                        .fullKey(fullKey)
                        .name(apiKey.getName())
                        .isLegacy(false)
                        .createdAt(apiKey.getCreatedAt())
                        .updatedAt(apiKey.getUpdatedAt())
                        .build();
            } catch (Exception e) {
                log.error("Failed to decrypt API key: id={}", id, e);
                throw new RuntimeException("Failed to decrypt API key", e);
            }
        } else {
            // Legacy哈希密钥：无法还原
            return RevealApiKeyResponse.builder()
                    .id(apiKey.getId())
                    .fullKey(null)
                    .name(apiKey.getName())
                    .isLegacy(true)
                    .createdAt(apiKey.getCreatedAt())
                    .updatedAt(apiKey.getUpdatedAt())
                    .build();
        }
    }

    /**
     * 重新生成密钥（升级到加密存储）
     */
    @Transactional
    public ApiKeyResponse regenerateApiKey(Long id) {
        log.info("Regenerating API key: id={}", id);

        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ApiKeyNotFoundException("API key not found with id: " + id));

        // 生成新密钥
        String newFullKey = CryptoUtil.generateApiKey();
        String encryptedKey = CryptoUtil.encryptApiKey(newFullKey);

        // 更新为加密存储
        apiKey.setKeyEncrypted(encryptedKey);
        apiKey.setIsLegacy(false);
        apiKey.setUpdatedAt(LocalDateTime.now());

        apiKey = apiKeyRepository.save(apiKey);
        log.info("API key regenerated successfully: id={}", id);

        return ApiKeyResponse.builder()
                .id(apiKey.getId())
                .keyPrefix(extractKeyPrefix(newFullKey))
                .fullKey(newFullKey)
                .name(apiKey.getName())
                .enabled(apiKey.getEnabled())
                .rateLimitRpm(apiKey.getRateLimitRpm())
                .rateLimitRpd(apiKey.getRateLimitRpd())
                .createdAt(apiKey.getCreatedAt())
                .updatedAt(apiKey.getUpdatedAt())
                .build();
    }

    /**
     * 转换为响应DTO
     */
    private ApiKeyResponse toResponse(ApiKey apiKey) {
        String keyPrefix = "";
        
        if (apiKey.isEncrypted()) {
            try {
                String decryptedKey = CryptoUtil.decryptApiKey(apiKey.getKeyEncrypted());
                keyPrefix = extractKeyPrefix(decryptedKey);
            } catch (Exception e) {
                log.warn("Failed to decrypt key prefix for id={}", apiKey.getId());
            }
        } else if (apiKey.getKeyHash() != null) {
            // Legacy密钥：返回哈希前8位
            keyPrefix = apiKey.getKeyHash().substring(0, Math.min(8, apiKey.getKeyHash().length())) + "...";
        }
        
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

    /**
     * 提取密钥前缀（前12个字符）
     */
    private String extractKeyPrefix(String fullKey) {
        if (fullKey == null || fullKey.length() <= 12) {
            return fullKey;
        }
        return fullKey.substring(0, 12) + "...";
    }
}
