package org.ai.llmGateway.exception;

/**
 * 速率限制异常
 */
public class RateLimitExceededException extends RuntimeException {

    private final long resetTime;

    public RateLimitExceededException(String message, long resetTime) {
        super(message);
        this.resetTime = resetTime;
    }

    public long getResetTime() {
        return resetTime;
    }
}

// 补充的类定义
