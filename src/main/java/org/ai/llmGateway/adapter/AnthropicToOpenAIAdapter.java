package org.ai.llmGateway.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Anthropic到OpenAI协议转换器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnthropicToOpenAIAdapter {

    private final ObjectMapper objectMapper;

    /**
     * 转换请求：Anthropic Messages -> OpenAI Chat Completions
     */
    public JsonNode convertRequest(JsonNode anthropicRequest) {
        log.debug("Converting Anthropic request to OpenAI format");

        ObjectNode openaiRequest = objectMapper.createObjectNode();

        // 提取model
        String model = anthropicRequest.has("model") ? anthropicRequest.get("model").asText() : "gpt-4";
        openaiRequest.put("model", model);

        // 转换messages
        ArrayNode openaiMessages = openaiRequest.putArray("messages");

        // 处理system字段
        if (anthropicRequest.has("system")) {
            ObjectNode systemMsg = openaiMessages.addObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", anthropicRequest.get("system").asText());
        }

        // 处理messages
        if (anthropicRequest.has("messages")) {
            JsonNode anthropicMessages = anthropicRequest.get("messages");
            
            for (JsonNode msg : anthropicMessages) {
                String role = msg.has("role") ? msg.get("role").asText() : "user";
                
                ObjectNode openaiMsg = openaiMessages.addObject();
                openaiMsg.put("role", role);
                
                if (msg.has("content")) {
                    JsonNode content = msg.get("content");
                    if (content.isTextual()) {
                        openaiMsg.put("content", content.asText());
                    } else if (content.isArray()) {
                        // 处理复杂content
                        openaiMsg.set("content", content);
                    } else {
                        openaiMsg.put("content", content.toString());
                    }
                }
            }
        }

        // 转换参数
        if (anthropicRequest.has("max_tokens")) {
            openaiRequest.set("max_tokens", anthropicRequest.get("max_tokens"));
        }

        if (anthropicRequest.has("temperature")) {
            openaiRequest.set("temperature", anthropicRequest.get("temperature"));
        }

        if (anthropicRequest.has("top_p")) {
            openaiRequest.set("top_p", anthropicRequest.get("top_p"));
        }

        if (anthropicRequest.has("stop_sequences")) {
            JsonNode stopSequences = anthropicRequest.get("stop_sequences");
            if (stopSequences.isArray() && stopSequences.size() > 0) {
                // OpenAI的stop可以是string或array，这里使用array
                openaiRequest.set("stop", stopSequences);
            }
        }

        if (anthropicRequest.has("stream")) {
            openaiRequest.set("stream", anthropicRequest.get("stream"));
        }

        log.debug("Converted OpenAI request: {}", openaiRequest);
        return openaiRequest;
    }

    /**
     * 转换响应：OpenAI Chat Completions -> Anthropic Messages
     */
    public JsonNode convertResponse(JsonNode openaiResponse, String originalModel) {
        log.debug("Converting OpenAI response to Anthropic format");

        ObjectNode anthropicResponse = objectMapper.createObjectNode();

        // 基础字段
        anthropicResponse.put("id", "msg_" + generateId());
        anthropicResponse.put("type", "message");
        anthropicResponse.put("role", "assistant");
        anthropicResponse.put("model", originalModel);

        // 提取content
        ArrayNode content = anthropicResponse.putArray("content");
        ObjectNode textBlock = content.addObject();
        textBlock.put("type", "text");

        if (openaiResponse.has("choices") && 
            openaiResponse.get("choices").isArray() && 
            openaiResponse.get("choices").size() > 0) {
            
            JsonNode choice = openaiResponse.get("choices").get(0);
            
            if (choice.has("message")) {
                JsonNode message = choice.get("message");
                if (message.has("content")) {
                    textBlock.put("text", message.get("content").asText());
                }
            }

            // stop_reason
            if (choice.has("finish_reason")) {
                String finishReason = choice.get("finish_reason").asText();
                anthropicResponse.put("stop_reason", mapFinishReason(finishReason));
            }
        } else {
            textBlock.put("text", "");
        }

        // usage
        if (openaiResponse.has("usage")) {
            JsonNode usage = openaiResponse.get("usage");
            ObjectNode anthropicUsage = anthropicResponse.putObject("usage");
            
            if (usage.has("prompt_tokens")) {
                anthropicUsage.set("input_tokens", usage.get("prompt_tokens"));
            }
            if (usage.has("completion_tokens")) {
                anthropicUsage.set("output_tokens", usage.get("completion_tokens"));
            }
        }

        log.debug("Converted Anthropic response: {}", anthropicResponse);
        return anthropicResponse;
    }

    /**
     * 转换流式响应：OpenAI SSE -> Anthropic SSE
     */
    public String convertStreamEvent(String openaiEvent, String originalModel) {
        // OpenAI SSE格式
        // data: {"choices":[{"delta":{"content":"Hello"}}]}

        // Anthropic SSE格式
        // data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}

        try {
            if (openaiEvent == null || !openaiEvent.startsWith("data: ")) {
                return null;
            }

            String jsonStr = openaiEvent.substring(6).trim();
            
            if ("[DONE]".equals(jsonStr)) {
                return "data: {\"type\":\"message_stop\"}\n\n";
            }

            JsonNode openaiData = objectMapper.readTree(jsonStr);

            // 检查是否有choices
            if (!openaiData.has("choices") || 
                !openaiData.get("choices").isArray() || 
                openaiData.get("choices").size() == 0) {
                return null;
            }

            JsonNode choice = openaiData.get("choices").get(0);
            ObjectNode anthropicData = objectMapper.createObjectNode();

            // 检查delta
            if (choice.has("delta")) {
                JsonNode delta = choice.get("delta");

                if (delta.has("content")) {
                    // 文本增量
                    anthropicData.put("type", "content_block_delta");
                    
                    ObjectNode deltaObj = anthropicData.putObject("delta");
                    deltaObj.put("type", "text_delta");
                    deltaObj.put("text", delta.get("content").asText());
                    
                    return "data: " + anthropicData.toString() + "\n\n";
                } else if (delta.has("role")) {
                    // 角色信息
                    anthropicData.put("type", "message_start");
                    ObjectNode message = anthropicData.putObject("message");
                    message.put("role", delta.get("role").asText());
                    message.put("model", originalModel);
                    
                    return "data: " + anthropicData.toString() + "\n\n";
                }
            }

            // 检查finish_reason
            if (choice.has("finish_reason")) {
                String finishReason = choice.get("finish_reason").asText();
                
                anthropicData.put("type", "message_delta");
                ObjectNode deltaObj = anthropicData.putObject("delta");
                deltaObj.put("stop_reason", mapFinishReason(finishReason));
                
                // usage
                if (openaiData.has("usage")) {
                    JsonNode usage = openaiData.get("usage");
                    ObjectNode anthropicUsage = anthropicData.putObject("usage");
                    if (usage.has("prompt_tokens")) {
                        anthropicUsage.set("input_tokens", usage.get("prompt_tokens"));
                    }
                    if (usage.has("completion_tokens")) {
                        anthropicUsage.set("output_tokens", usage.get("completion_tokens"));
                    }
                }
                
                return "data: " + anthropicData.toString() + "\n\n";
            }

            return null;

        } catch (Exception e) {
            log.error("Failed to convert stream event", e);
            return null;
        }
    }

    /**
     * 映射finish_reason
     */
    private String mapFinishReason(String openaiReason) {
        return switch (openaiReason) {
            case "stop" -> "end_turn";
            case "length" -> "max_tokens";
            case "tool_calls" -> "tool_use";
            case "content_filter" -> "stop_sequence";
            default -> "end_turn";
        };
    }

    private String generateId() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }
}
