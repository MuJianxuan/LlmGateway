package org.ai.llmGateway.exception;

/**
 * API密钥未找到异常
 */
public class ApiKeyNotFoundException extends RuntimeException {

    public ApiKeyNotFoundException(String message) {
        super(message);
    }
}
