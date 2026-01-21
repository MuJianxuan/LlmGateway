package org.ai.llmGateway.util;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 加密工具类
 * 用于API密钥的AES-256-GCM加密和SHA256哈希
 */
public class CryptoUtil {

    private static final String AES_GCM_ALGORITHM = "AES/GCM/NoPadding";
    private static final String AES_ALGORITHM = "AES";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;
    private static final String SHA256_ALGORITHM = "SHA-256";

    /**
     * 从环境变量获取加密密钥（必须32字节用于AES-256）
     */
    private static byte[] getEncryptionKey() {
        String keyEnv = System.getenv("LLM_GATEWAY_ENCRYPTION_KEY");
        if (keyEnv == null || keyEnv.isEmpty()) {
            // 生成一个默认密钥（仅用于开发环境，生产环境必须设置环境变量）
            keyEnv = "llm-gateway-default-encryption-key-32b";
        }

        try {
            // 使用SHA256确保密钥长度为32字节
            MessageDigest digest = MessageDigest.getInstance(SHA256_ALGORITHM);
            return digest.digest(keyEnv.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate encryption key", e);
        }
    }

    /**
     * AES-256-GCM加密
     *
     * @param plaintext 明文
     * @return Base64编码的密文（IV + 密文 + Tag）
     */
    public static String encrypt(String plaintext) {
        try {
            byte[] key = getEncryptionKey();
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            SecretKeySpec secretKey = new SecretKeySpec(key, AES_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);

            Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec);

            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // 组合: IV (12) + 密文
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            byteBuffer.put(iv);
            byteBuffer.put(ciphertext);

            return Base64.getUrlEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * AES-256-GCM解密
     *
     * @param ciphertext Base64编码的密文
     * @return 明文
     */
    public static String decrypt(String ciphertext) {
        try {
            byte[] key = getEncryptionKey();
            byte[] decoded = Base64.getUrlDecoder().decode(ciphertext);

            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);

            byte[] encrypted = new byte[byteBuffer.remaining()];
            byteBuffer.get(encrypted);

            SecretKeySpec secretKey = new SecretKeySpec(key, AES_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);

            Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);

            byte[] plaintext = cipher.doFinal(encrypted);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * SHA256哈希
     *
     * @param input 输入字符串
     * @return 十六进制哈希值
     */
    public static String sha256Hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA256_ALGORITHM);
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 hashing failed", e);
        }
    }

    /**
     * 生成API密钥
     * 格式: lgw_ + 24位URL-safe Base64随机字符
     *
     * @return API密钥
     */
    public static String generateApiKey() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[18]; // 18字节 -> 24位Base64字符
        random.nextBytes(bytes);
        String randomPart = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return "lgw_" + randomPart.substring(0, 24);
    }

    /**
     * 加密API密钥（专用方法，与Provider密钥使用相同的加密方式）
     *
     * @param apiKey 明文密钥
     * @return 加密后的密钥
     */
    public static String encryptApiKey(String apiKey) {
        return encrypt(apiKey);
    }

    /**
     * 解密API密钥（专用方法）
     *
     * @param encryptedApiKey 加密后的密钥
     * @return 明文密钥
     */
    public static String decryptApiKey(String encryptedApiKey) {
        return decrypt(encryptedApiKey);
    }
}
