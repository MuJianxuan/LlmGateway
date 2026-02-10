package org.ai.llmGateway.exception;

/**
 * 渠道未找到异常
 */
public class ChannelNotFoundException extends RuntimeException {

    public ChannelNotFoundException(String message) {
        super(message);
    }
}
