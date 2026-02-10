package org.ai.llmGateway.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AnthropicToOpenAIAdapter 单元测试
 * 测试Anthropic协议到OpenAI协议的转换
 */
class AnthropicToOpenAIAdapterTest {

    private AnthropicToOpenAIAdapter adapter;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        adapter = new AnthropicToOpenAIAdapter(objectMapper);
    }

    @Test
    void testConvertRequest_SimpleMessage() throws Exception {
        // Anthropic Request
        String anthropicJson = "{"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello!\"}],"
            + "\"temperature\":0.7,"
            + "\"max_tokens\":1000"
            + "}";

        JsonNode anthropicRequest = objectMapper.readTree(anthropicJson);

        // Convert
        JsonNode openaiRequest = adapter.convertRequest(anthropicRequest);

        // Verify
        assertNotNull(openaiRequest);
        assertEquals("claude-3-5-sonnet", openaiRequest.get("model").asText());
        assertEquals(0.7, openaiRequest.get("temperature").asDouble(), 0.001);
        assertEquals(1000, openaiRequest.get("max_tokens").asInt());

        assertNotNull(openaiRequest.get("messages"));
        assertTrue(openaiRequest.get("messages").isArray());
        assertEquals(1, openaiRequest.get("messages").size());

        JsonNode message = openaiRequest.get("messages").get(0);
        assertEquals("user", message.get("role").asText());
        assertEquals("Hello!", message.get("content").asText());
    }

    @Test
    void testConvertRequest_WithSystemMessage() throws Exception {
        // Anthropic Request with system message
        String anthropicJson = "{"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"system\":\"You are a helpful assistant.\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello!\"}],"
            + "\"temperature\":0.7"
            + "}";

        JsonNode anthropicRequest = objectMapper.readTree(anthropicJson);

        // Convert
        JsonNode openaiRequest = adapter.convertRequest(anthropicRequest);

        // Verify
        assertNotNull(openaiRequest);
        assertNotNull(openaiRequest.get("messages"));

        // System message should be prepended
        assertEquals(2, openaiRequest.get("messages").size());
        assertEquals("system", openaiRequest.get("messages").get(0).get("role").asText());
        assertEquals("You are a helpful assistant.", openaiRequest.get("messages").get(0).get("content").asText());
        assertEquals("user", openaiRequest.get("messages").get(1).get("role").asText());
    }

    @Test
    void testConvertRequest_WithMultipleMessages() throws Exception {
        // Anthropic Request with conversation
        String anthropicJson = "{"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"messages\":["
            + "  {\"role\":\"user\",\"content\":\"Hello\"},"
            + "  {\"role\":\"assistant\",\"content\":\"Hi there!\"},"
            + "  {\"role\":\"user\",\"content\":\"How are you?\"}"
            + "],"
            + "\"temperature\":0.5,"
            + "\"max_tokens\":2000"
            + "}";

        JsonNode anthropicRequest = objectMapper.readTree(anthropicJson);

        // Convert
        JsonNode openaiRequest = adapter.convertRequest(anthropicRequest);

        // Verify
        assertNotNull(openaiRequest);
        assertNotNull(openaiRequest.get("messages"));
        assertEquals(3, openaiRequest.get("messages").size());

        // Verify each message
        assertEquals("user", openaiRequest.get("messages").get(0).get("role").asText());
        assertEquals("Hello", openaiRequest.get("messages").get(0).get("content").asText());

        assertEquals("assistant", openaiRequest.get("messages").get(1).get("role").asText());
        assertEquals("Hi there!", openaiRequest.get("messages").get(1).get("content").asText());

        assertEquals("user", openaiRequest.get("messages").get(2).get("role").asText());
        assertEquals("How are you?", openaiRequest.get("messages").get(2).get("content").asText());
    }

    @Test
    void testConvertRequest_TopP() throws Exception {
        // Anthropic Request with top_p
        String anthropicJson = "{"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}],"
            + "\"top_p\":0.9"
            + "}";

        JsonNode anthropicRequest = objectMapper.readTree(anthropicJson);
        JsonNode openaiRequest = adapter.convertRequest(anthropicRequest);

        // Verify
        assertNotNull(openaiRequest);
        assertTrue(openaiRequest.has("top_p"));
        assertEquals(0.9, openaiRequest.get("top_p").asDouble(), 0.001);
    }

    @Test
    void testConvertRequest_StopSequences() throws Exception {
        // Anthropic Request with stop_sequences
        String anthropicJson = "{"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}],"
            + "\"stop_sequences\":[\"END\",\"STOP\"]"
            + "}";

        JsonNode anthropicRequest = objectMapper.readTree(anthropicJson);
        JsonNode openaiRequest = adapter.convertRequest(anthropicRequest);

        // Verify
        assertNotNull(openaiRequest);
        assertTrue(openaiRequest.has("stop"));
        assertTrue(openaiRequest.get("stop").isArray());
        assertEquals(2, openaiRequest.get("stop").size());
        assertEquals("END", openaiRequest.get("stop").get(0).asText());
        assertEquals("STOP", openaiRequest.get("stop").get(1).asText());
    }
}
