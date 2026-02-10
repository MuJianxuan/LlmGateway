package org.ai.llmGateway.service;

import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.repository.ApiKeyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ApiKeyServiceIntegrationTest {

    @Autowired
    private ApiKeyRepository apiKeyRepository;

    @Test
    void testCreateApiKeyWithNullKeyHash_Success() {
        // 直接测试实体保存，验证新密钥创建时keyHash可以为null
        ApiKey apiKey = new ApiKey();
        apiKey.setKeyEncrypted("encrypted_test_value");
        apiKey.setKeyHash(null);  // 新密钥不设置keyHash
        apiKey.setIsLegacy(false);  // 标记为新式加密密钥
        apiKey.setName("test-key");
        apiKey.setEnabled(true);
        apiKey.setRateLimitRpm(100);
        apiKey.setRateLimitRpd(1000);

        // 保存应该成功，不会违反NOT NULL约束
        ApiKey savedApiKey = apiKeyRepository.save(apiKey);

        // 验证保存成功
        assertNotNull(savedApiKey);
        assertNotNull(savedApiKey.getId());
        assertNull(savedApiKey.getKeyHash()); // 验证keyHash确实为null
        assertEquals("test-key", savedApiKey.getName());
        assertFalse(savedApiKey.getIsLegacy());
    }
}