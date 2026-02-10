package org.ai.llmGateway.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * StreamLogCollector单元测试
 */
class StreamLogCollectorTest {

    private ObjectMapper objectMapper;
    private StreamLogCollector collector;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        collector = new StreamLogCollector(objectMapper);
    }

    @Test
    void testAppendChunk() {
        String chunk1 = "data: {\"choices\":[{\"delta\":{\"content\":\"Hello\"}}]}\n\n";
        String chunk2 = "data: {\"choices\":[{\"delta\":{\"content\":\"World\"}}]}\n\n";

        collector.appendChunk(chunk1);
        collector.appendChunk(chunk2);

        String fullResponse = collector.getFullResponse();
        assertTrue(fullResponse.contains("Hello"));
        assertTrue(fullResponse.contains("World"));
        assertEquals(2, collector.getChunkCount());
    }

    @Test
    void testExtractTokenCount_OpenAIFormat() {
        String usageEvent = "data: {\"choices\":[{\"delta\":{}}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":20,\"total_tokens\":30}}\n";

        collector.appendChunk(usageEvent);

        Integer tokenCount = collector.extractTokenCount();
        assertNotNull(tokenCount);
        assertEquals(30, tokenCount);
    }

    @Test
    void testExtractTokenCount_AnthropicFormat() {
        String usageEvent = "data: {\"type\":\"message_delta\",\"usage\":{\"input_tokens\":10,\"output_tokens\":20}}\n";

        collector.appendChunk(usageEvent);

        Integer tokenCount = collector.extractTokenCount();
        assertNotNull(tokenCount);
        assertEquals(30, tokenCount);
    }

    @Test
    void testExtractTokenCount_NoUsage() {
        String chunk = "data: {\"choices\":[{\"delta\":{\"content\":\"Hello\"}}]}\n";

        collector.appendChunk(chunk);

        Integer tokenCount = collector.extractTokenCount();
        assertNull(tokenCount);
    }

    @Test
    void testExtractTokenCount_DoneEvent() {
        String doneEvent = "data: [DONE]\n";

        collector.appendChunk(doneEvent);

        Integer tokenCount = collector.extractTokenCount();
        assertNull(tokenCount);
    }

    @Test
    void testEmptyCollector() {
        assertTrue(collector.isEmpty());
        assertEquals(0, collector.getChunkCount());
        assertEquals("", collector.getFullResponse());
    }

    @Test
    void testReset() {
        collector.appendChunk("data: {\"test\":\"data\"}\n");
        assertFalse(collector.isEmpty());
        assertEquals(1, collector.getChunkCount());

        collector.reset();

        assertTrue(collector.isEmpty());
        assertEquals(0, collector.getChunkCount());
        assertEquals("", collector.getFullResponse());
    }

    @Test
    void testAppendNullChunk() {
        collector.appendChunk(null);
        assertTrue(collector.isEmpty());
    }

    @Test
    void testAppendEmptyChunk() {
        collector.appendChunk("");
        assertTrue(collector.isEmpty());
    }

    @Test
    void testMultipleUsageEvents() {
        String usageEvent1 = "data: {\"choices\":[{\"delta\":{\"content\":\"Hello\"}}]}\n";
        String usageEvent2 = "data: {\"choices\":[{\"delta\":{\"content\":\"World\"}}],\"usage\":{\"total_tokens\":50}}\n";

        collector.appendChunk(usageEvent1);
        collector.appendChunk(usageEvent2);

        // 应该使用最后一个usage事件
        Integer tokenCount = collector.extractTokenCount();
        assertNotNull(tokenCount);
        assertEquals(50, tokenCount);
    }
}
