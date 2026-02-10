package org.ai.llmGateway.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * OpenAI到Anthropic协议转换器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAIToAnthropicAdapter {

    private final ObjectMapper objectMapper;

    /**
     * 转换请求：OpenAI Chat Completions -> Anthropic Messages
     */
    public JsonNode convertRequest(JsonNode openaiRequest) {
        log.debug("Converting OpenAI request to Anthropic format");

        ObjectNode anthropicRequest = objectMapper.createObjectNode();

        // 提取model
        String model = openaiRequest.has("model") ? openaiRequest.get("model").asText() : "claude-3-5-sonnet-20241022";
        anthropicRequest.put("model", model);

        // 转换messages
        ArrayNode anthropicMessages = anthropicRequest.putArray("messages");
        
        if (openaiRequest.has("messages")) {
            JsonNode openaiMessages = openaiRequest.get("messages");
            
            // 处理system message
            StringBuilder systemContent = new StringBuilder();
            
            for (JsonNode msg : openaiMessages) {
                String role = msg.has("role") ? msg.get("role").asText() : "user";
                
                if ("system".equals(role)) {
                    // Anthropic将system作为单独字段
                    if (msg.has("content")) {
                        systemContent.append(msg.get("content").asText());
                    }
                } else if ("user".equals(role) || "assistant".equals(role)) {
                    ObjectNode anthropicMsg = anthropicMessages.addObject();
                    anthropicMsg.put("role", role);
                    
                    if (msg.has("content")) {
                        JsonNode content = msg.get("content");
                        if (content.isTextual()) {
                            anthropicMsg.put("content", content.asText());
                        } else if (content.isArray()) {
                            // 处理复杂content（如图片）
                            anthropicMsg.set("content", content);
                        } else {
                            anthropicMsg.put("content", content.toString());
                        }
                    }
                }
            }
            
            // 添加system字段（如果有）
            if (systemContent.length() > 0) {
                anthropicRequest.put("system", systemContent.toString());
            }
        }

        // 转换参数
        if (openaiRequest.has("max_tokens")) {
            anthropicRequest.set("max_tokens", openaiRequest.get("max_tokens"));
        } else {
            // Anthropic要求max_tokens
            anthropicRequest.put("max_tokens", 4096);
        }

        if (openaiRequest.has("temperature")) {
            double temp = openaiRequest.get("temperature").asDouble();
            // Anthropic限制temperature在[0, 1]
            anthropicRequest.put("temperature", Math.min(1.0, Math.max(0.0, temp)));
        }

        if (openaiRequest.has("top_p")) {
            anthropicRequest.set("top_p", openaiRequest.get("top_p"));
        }

        if (openaiRequest.has("stop")) {
            JsonNode stop = openaiRequest.get("stop");
            if (stop.isArray()) {
                anthropicRequest.set("stop_sequences", stop);
            } else if (stop.isTextual()) {
                ArrayNode stopSequences = anthropicRequest.putArray("stop_sequences");
                stopSequences.add(stop.asText());
            }
        }

        if (openaiRequest.has("stream")) {
            anthropicRequest.set("stream", openaiRequest.get("stream"));
        }

        log.debug("Converted Anthropic request: {}", anthropicRequest);
        return anthropicRequest;
    }

    /**
     * 转换响应：Anthropic Messages -> OpenAI Chat Completions
     */
    public JsonNode convertResponse(JsonNode anthropicResponse, String originalModel) {
        log.debug("Converting Anthropic response to OpenAI format");

        ObjectNode openaiResponse = objectMapper.createObjectNode();

        // OpenAI格式
        openaiResponse.put("id", "chatcmpl-" + generateId());
        openaiResponse.put("object", "chat.completion");
        openaiResponse.put("created", System.currentTimeMillis() / 1000);
        openaiResponse.put("model", originalModel);

        // 转换choices
        ArrayNode choices = openaiResponse.putArray("choices");
        ObjectNode choice = choices.addObject();

        // 映射role
        String role = "assistant";
        if (anthropicResponse.has("role")) {
            role = anthropicResponse.get("role").asText();
        }
        choice.put("index", 0);
        choice.put("role", role);

        // 提取content
        ObjectNode message = choice.putObject("message");
        message.put("role", role);

        if (anthropicResponse.has("content")) {
            JsonNode content = anthropicResponse.get("content");
            if (content.isArray() && content.size() > 0) {
                // Anthropic返回的content是数组
                JsonNode firstContent = content.get(0);
                if (firstContent.has("text")) {
                    message.put("content", firstContent.get("text").asText());
                } else {
                    message.put("content", content.toString());
                }
            } else if (content.isTextual()) {
                message.put("content", content.asText());
            } else {
                message.put("content", content.toString());
            }
        } else {
            message.put("content", "");
        }

        // finish_reason
        if (anthropicResponse.has("stop_reason")) {
            String stopReason = anthropicResponse.get("stop_reason").asText();
            String finishReason = mapStopReason(stopReason);
            choice.put("finish_reason", finishReason);
        } else {
            choice.put("finish_reason", "stop");
        }

        // usage
        if (anthropicResponse.has("usage")) {
            JsonNode usage = anthropicResponse.get("usage");
            ObjectNode openaiUsage = openaiResponse.putObject("usage");
            
            if (usage.has("input_tokens")) {
                openaiUsage.set("prompt_tokens", usage.get("input_tokens"));
            }
            if (usage.has("output_tokens")) {
                openaiUsage.set("completion_tokens", usage.get("output_tokens"));
            }
            openaiUsage.put("total_tokens", 
                (usage.has("input_tokens") ? usage.get("input_tokens").asInt() : 0) +
                (usage.has("output_tokens") ? usage.get("output_tokens").asInt() : 0)
            );
        }

        log.debug("Converted OpenAI response: {}", openaiResponse);
        return openaiResponse;
    }

    /**
     * 转换流式响应：Anthropic SSE -> OpenAI SSE
     */
    public String convertStreamEvent(String anthropicEvent, String originalModel) {
        // Anthropic SSE格式
        // data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}

        // OpenAI SSE格式
        // data: {"choices":[{"delta":{"content":"Hello"}}]}

        try {
            if (anthropicEvent == null || !anthropicEvent.startsWith("data: ")) {
                return null;
            }

            String jsonStr = anthropicEvent.substring(6).trim();
            
            if ("[DONE]".equals(jsonStr)) {
                return "data: [DONE]\n\n";
            }

            JsonNode anthropicData = objectMapper.readTree(jsonStr);
            String eventType = anthropicData.has("type") ? anthropicData.get("type").asText() : "";

            ObjectNode openaiData = objectMapper.createObjectNode();
            ArrayNode choices = openaiData.putArray("choices");
            ObjectNode choice = choices.addObject();
            ObjectNode delta = choice.putObject("delta");

            switch (eventType) {
                case "message_start":
                    // 开始消息
                    choice.put("role", "assistant");
                    break;

                case "content_block_delta":
                    // 内容增量
                    if (anthropicData.has("delta") && 
                        anthropicData.get("delta").has("text")) {
                        String text = anthropicData.get("delta").get("text").asText();
                        delta.put("content", text);
                    }
                    break;

                case "message_delta":
                    // 结束消息
                    if (anthropicData.has("delta") && 
                        anthropicData.get("delta").has("stop_reason")) {
                        String stopReason = anthropicData.get("delta").get("stop_reason").asText();
                        choice.put("finish_reason", mapStopReason(stopReason));
                    }
                    
                    // usage
                    if (anthropicData.has("usage")) {
                        JsonNode usage = anthropicData.get("usage");
                        ObjectNode openaiUsage = openaiData.putObject("usage");
                        if (usage.has("input_tokens")) {
                            openaiUsage.set("prompt_tokens", usage.get("input_tokens"));
                        }
                        if (usage.has("output_tokens")) {
                            openaiUsage.set("completion_tokens", usage.get("output_tokens"));
                        }
                    }
                    break;

                case "message_stop":
                    // 消息结束
                    return "data: [DONE]\n\n";

                default:
                    // 其他事件类型忽略
                    return null;
            }

            return "data: " + openaiData.toString() + "\n\n";

        } catch (Exception e) {
            log.error("Failed to convert stream event", e);
            return null;
        }
    }

    /**
     * 映射stop_reason
     */
    private String mapStopReason(String anthropicReason) {
        return switch (anthropicReason) {
            case "end_turn" -> "stop";
            case "max_tokens" -> "length";
            case "stop_sequence" -> "stop";
            case "tool_use" -> "tool_calls";
            default -> "stop";
        };
    }

    private String generateId() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 29);
    }
}
