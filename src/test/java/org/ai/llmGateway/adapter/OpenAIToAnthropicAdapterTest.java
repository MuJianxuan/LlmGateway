package org.ai.llmGateway.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OpenAIToAnthropicAdapter 单元测试
 * 测试OpenAI协议到Anthropic协议的转换
 */
class OpenAIToAnthropicAdapterTest {

    private OpenAIToAnthropicAdapter adapter;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        adapter = new OpenAIToAnthropicAdapter(objectMapper);
    }

    @Test
    void testConvertRequest_SimpleMessage() throws Exception {
        // OpenAI Request
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello!\"}],"
            + "\"temperature\":0.7,"
            + "\"max_tokens\":1000"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);

        // Convert
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify
        assertNotNull(anthropicRequest);
        assertEquals("gpt-4", anthropicRequest.get("model").asText());
        assertEquals(0.7, anthropicRequest.get("temperature").asDouble(), 0.001);
        assertEquals(1000, anthropicRequest.get("max_tokens").asInt());

        assertNotNull(anthropicRequest.get("messages"));
        assertTrue(anthropicRequest.get("messages").isArray());
        assertEquals(1, anthropicRequest.get("messages").size());

        JsonNode message = anthropicRequest.get("messages").get(0);
        assertEquals("user", message.get("role").asText());
        assertNotNull(message.get("content"));
        assertEquals("Hello!", message.get("content").asText());
    }

    @Test
    void testConvertRequest_WithSystemMessage() throws Exception {
        // OpenAI Request with system message
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":["
            + "  {\"role\":\"system\",\"content\":\"You are a helpful assistant.\"},"
            + "  {\"role\":\"user\",\"content\":\"Hello!\"}"
            + "],"
            + "\"temperature\":0.7"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);

        // Convert
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify
        assertNotNull(anthropicRequest);
        assertNotNull(anthropicRequest.get("system"));
        assertEquals("You are a helpful assistant.", anthropicRequest.get("system").asText());

        // System message should be removed from messages array
        assertNotNull(anthropicRequest.get("messages"));
        assertEquals(1, anthropicRequest.get("messages").size());
        assertEquals("user", anthropicRequest.get("messages").get(0).get("role").asText());
    }

    @Test
    void testConvertRequest_WithMultipleMessages() throws Exception {
        // OpenAI Request with conversation
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":["
            + "  {\"role\":\"user\",\"content\":\"Hello\"},"
            + "  {\"role\":\"assistant\",\"content\":\"Hi there!\"},"
            + "  {\"role\":\"user\",\"content\":\"How are you?\"}"
            + "],"
            + "\"temperature\":0.5,"
            + "\"max_tokens\":2000"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);

        // Convert
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify
        assertNotNull(anthropicRequest);
        assertNotNull(anthropicRequest.get("messages"));
        assertEquals(3, anthropicRequest.get("messages").size());

        // Verify each message
        assertEquals("user", anthropicRequest.get("messages").get(0).get("role").asText());
        assertEquals("assistant", anthropicRequest.get("messages").get(1).get("role").asText());
        assertEquals("user", anthropicRequest.get("messages").get(2).get("role").asText());
    }

    @Test
    void testConvertRequest_TopP() throws Exception {
        // OpenAI Request with top_p
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}],"
            + "\"top_p\":0.9"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify
        assertNotNull(anthropicRequest);
        assertTrue(anthropicRequest.has("top_p"));
        assertEquals(0.9, anthropicRequest.get("top_p").asDouble(), 0.001);
    }

    @Test
    void testConvertRequest_DefaultMaxTokens() throws Exception {
        // OpenAI Request without max_tokens
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify - should add default max_tokens
        assertNotNull(anthropicRequest);
        assertTrue(anthropicRequest.has("max_tokens"));
        assertEquals(4096, anthropicRequest.get("max_tokens").asInt());
    }

    @Test
    void testConvertRequest_TemperatureClamping() throws Exception {
        // OpenAI Request with temperature > 1.0
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}],"
            + "\"temperature\":1.5"
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify - should clamp to 1.0
        assertNotNull(anthropicRequest);
        assertEquals(1.0, anthropicRequest.get("temperature").asDouble(), 0.001);
    }

    @Test
    void testConvertRequest_StopSequence() throws Exception {
        // OpenAI Request with stop sequence
        String openaiJson = "{"
            + "\"model\":\"gpt-4\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}],"
            + "\"stop\":\"END\""
            + "}";

        JsonNode openaiRequest = objectMapper.readTree(openaiJson);
        JsonNode anthropicRequest = adapter.convertRequest(openaiRequest);

        // Verify
        assertNotNull(anthropicRequest);
        assertTrue(anthropicRequest.has("stop_sequences"));
        assertTrue(anthropicRequest.get("stop_sequences").isArray());
        assertEquals(1, anthropicRequest.get("stop_sequences").size());
        assertEquals("END", anthropicRequest.get("stop_sequences").get(0).asText());
    }
}
