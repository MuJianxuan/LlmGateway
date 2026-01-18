package org.ai.llmGateway.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CryptoUtil 单元测试
 */
class CryptoUtilTest {

    @Test
    void testEncryptDecrypt() {
        String originalText = "sk-test123456789";

        // 加密
        String encrypted = CryptoUtil.encrypt(originalText);
        assertNotNull(encrypted);
        assertNotEquals(originalText, encrypted);

        // 解密
        String decrypted = CryptoUtil.decrypt(encrypted);
        assertEquals(originalText, decrypted);
    }

    @Test
    void testSha256Hash() {
        String input = "test-input";
        String hash = CryptoUtil.sha256Hash(input);

        assertNotNull(hash);
        assertEquals(64, hash.length());  // SHA256输出64个十六进制字符

        // 相同输入应产生相同哈希
        String hash2 = CryptoUtil.sha256Hash(input);
        assertEquals(hash, hash2);

        // 不同输入应产生不同哈希
        String hash3 = CryptoUtil.sha256Hash("different-input");
        assertNotEquals(hash, hash3);
    }

    @Test
    void testGenerateApiKey() {
        String apiKey = CryptoUtil.generateApiKey();

        assertNotNull(apiKey);
        assertTrue(apiKey.startsWith("lgw_"));
        assertEquals(4 + 24, apiKey.length());  // "lgw_" + 24字符
    }

    @Test
    void testGenerateApiKey_Uniqueness() {
        String key1 = CryptoUtil.generateApiKey();
        String key2 = CryptoUtil.generateApiKey();

        assertNotEquals(key1, key2);
    }
}
