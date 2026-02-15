package org.ai.llmGateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.util.CryptoUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/**
 * LlmProviderService Responses API 测试
 * 使用MockRestServiceServer模拟外部LLM API，测试Responses API的HTTP调用流程
 */
class LlmProviderServiceResponsesTest {

    private LlmProviderService llmProviderService;
    private RestTemplate restTemplate;
    private ObjectMapper objectMapper;
    private MockRestServiceServer mockServer;

    private Provider openaiProvider;
    private Channel testChannel;

    @BeforeEach
    void setUp() throws Exception {
        // 创建RestTemplate和ObjectMapper
        restTemplate = new RestTemplate();
        objectMapper = new ObjectMapper();
        llmProviderService = new LlmProviderService(restTemplate, WebClient.builder(), objectMapper);

        // 初始化MockRestServiceServer
        mockServer = MockRestServiceServer.createServer(restTemplate);

        // 创建支持Responses API的OpenAI Provider
        openaiProvider = new Provider();
        openaiProvider.setId(1L);
        openaiProvider.setName("openai-responses");
        openaiProvider.setProviderType("openai");
        openaiProvider.setBaseUrl("https://api.openai.com");
        openaiProvider.setApiKeyEncrypted(CryptoUtil.encrypt("sk-test-responses-key"));
        openaiProvider.setEnabled(true);
        openaiProvider.setSupportsResponsesApi(true);

        // 创建测试Channel
        testChannel = new Channel();
        testChannel.setId(1L);
        testChannel.setName("gpt-4.1-channel");
        testChannel.setProviderId(1L);
        testChannel.setModelAlias("gpt-4.1");
        testChannel.setModelName("gpt-4.1");
        testChannel.setEnabled(true);
        testChannel.setCreatedAt(LocalDateTime.now());
    }

    @AfterEach
    void tearDown() {
        mockServer.verify();
    }

    @Test
    void testCallOpenAIResponses_Success() throws Exception {
        // 准备请求数据
        JsonNode request = objectMapper.readTree(
            "{\"model\":\"gpt-4.1\",\"input\":[{\"role\":\"user\",\"content\":\"Hello!\"}]}"
        );

        // 准备Responses API格式的响应
        String successResponse = "{"
            + "\"id\":\"resp_abc123\","
            + "\"object\":\"response\","
            + "\"created\":1699000000,"
            + "\"model\":\"gpt-4.1\","
            + "\"output\":[{"
            + "  \"role\":\"assistant\","
            + "  \"content\":[{\"type\":\"text\",\"text\":\"Hello! How can I help you?\"}]"
            + "}],"
            + "\"usage\":{\"total_tokens\":30}"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer sk-test-responses-key"))
            .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.model").value("gpt-4.1"))
            .andExpect(jsonPath("$.input[0].content").value("Hello!"))
            .andRespond(withSuccess(successResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertTrue(response.isSuccess(), "Response should be successful");
        assertEquals(200, response.getStatusCode());
        assertNotNull(response.getResponse());
        assertTrue(response.getResponse().contains("Hello! How can I help you?"));
        assertEquals(30, response.getTokenCount());
    }

    @Test
    void testCallOpenAIResponses_ProviderNotSupported() throws Exception {
        // 创建不支持Responses API的Provider
        Provider unsupportedProvider = new Provider();
        unsupportedProvider.setId(2L);
        unsupportedProvider.setName("openai-old");
        unsupportedProvider.setProviderType("openai");
        unsupportedProvider.setSupportsResponsesApi(false); // 不支持

        JsonNode request = objectMapper.readTree(
            "{\"model\":\"gpt-4.1\",\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, unsupportedProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "Response should fail");
        assertEquals(400, response.getStatusCode());
        assertTrue(response.getError().contains("does not support Responses API"));
    }

    @Test
    void testCallOpenAIResponses_Unauthorized() throws Exception {
        // 准备请求数据
        JsonNode request = objectMapper.readTree(
            "{\"model\":\"gpt-4.1\",\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        String errorResponse = "{"
            + "\"error\":{"
            + "  \"message\":\"Invalid API key\","
            + "  \"type\":\"invalid_request_error\","
            + "  \"code\":\"invalid_api_key\""
            + "}"
            + "}";

        // 设置期望 - 使用401状态码
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED)
                .body(errorResponse)
                .contentType(MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess());
        assertEquals(401, response.getStatusCode());
        assertTrue(response.getError().contains("Invalid API key"));
    }

    @Test
    void testCallOpenAIResponses_WithTools() throws Exception {
        // 准备包含工具调用的请求数据
        JsonNode request = objectMapper.readTree(
            "{"
              + "\"model\":\"gpt-4.1\","
              + "\"input\":[{\"role\":\"user\",\"content\":\"What is the weather in Tokyo?\"}],"
              + "\"tools\":[{"
              + "  \"type\":\"function\","
              + "  \"function\":{"
              + "    \"name\":\"get_weather\","
              + "    \"parameters\":{"
              + "      \"type\":\"object\","
              + "      \"properties\":{"
              + "        \"location\":{\"type\":\"string\"}"
              + "      }"
              + "    }"
              + "  }"
              + "}]"
            + "}"
        );

        // 准备工具调用响应
        String toolCallResponse = "{"
            + "\"id\":\"resp_xyz789\","
            + "\"object\":\"response\","
            + "\"output\":[{"
            + "  \"role\":\"assistant\","
            + "  \"content\":[],"
            + "  \"tool_calls\":[{"
            + "    \"id\":\"call_abc123\","
            + "    \"type\":\"function\","
            + "    \"function\":{"
            + "      \"name\":\"get_weather\","
            + "      \"arguments\":\"{\\\"location\\\":\\\"Tokyo\\\"}\""
            + "    }"
            + "  }]"
            + "}]"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.tools").isArray())
            .andRespond(withSuccess(toolCallResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getResponse().contains("tool_calls"));
    }

    @Test
    void testCallOpenAIResponses_WithStructuredOutput() throws Exception {
        // 准备包含结构化输出的请求数据
        JsonNode request = objectMapper.readTree(
            "{"
              + "\"model\":\"gpt-4.1\","
              + "\"input\":[{\"role\":\"user\",\"content\":\"Extract name and age\"}],"
              + "\"text_format\":{"
              + "  \"type\":\"json_schema\","
              + "  \"json_schema\":{"
              + "    \"name\":\"person\","
              + "    \"schema\":{"
              + "      \"type\":\"object\","
              + "      \"properties\":{"
              + "        \"name\":{\"type\":\"string\"},"
              + "        \"age\":{\"type\":\"integer\"}"
              + "      },"
              + "      \"required\":[\"name\",\"age\"]"
              + "    }"
              + "  }"
              + "}"
            + "}"
        );

        // 准备结构化输出响应
        String structuredOutput = "{"
            + "\"id\":\"resp_structured_123\","
            + "\"object\":\"response\","
            + "\"output\":[{"
            + "  \"role\":\"assistant\","
            + "  \"content\":[{\"type\":\"text\",\"text\":\"{\\\"name\\\":\\\"John\\\",\\\"age\\\":25}\"}]"
            + "}]"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.text_format").exists())
            .andRespond(withSuccess(structuredOutput, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getResponse().contains("John"));
    }

    @Test
    void testCallOpenAIResponsesStream_Success() throws Exception {
        // 创建支持Responses API的Provider
        Provider streamingProvider = new Provider();
        streamingProvider.setId(1L);
        streamingProvider.setName("openai-streaming");
        streamingProvider.setProviderType("openai");
        streamingProvider.setSupportsResponsesApi(true);

        JsonNode request = objectMapper.readTree(
            "{\"model\":\"gpt-4.1\",\"stream\":true,\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        // 注意: WebClient的流式测试需要使用不同的mock方式
        // 这里我们只测试方法调用是否正确，不测试实际的流式响应
        assertDoesNotThrow(() -> {
            Flux<String> result = llmProviderService.callLlmStream(
                testChannel, streamingProvider, request, "responses"
            );
            assertNotNull(result);
        });
    }

    @Test
    void testCallOpenAIResponsesStream_ProviderNotSupported() throws Exception {
        // 创建不支持Responses API的Provider
        Provider unsupportedProvider = new Provider();
        unsupportedProvider.setId(2L);
        unsupportedProvider.setName("openai-old");
        unsupportedProvider.setProviderType("openai");
        unsupportedProvider.setSupportsResponsesApi(false);

        JsonNode request = objectMapper.readTree(
            "{\"model\":\"gpt-4.1\",\"stream\":true,\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        // 执行调用
        Flux<String> result = llmProviderService.callLlmStream(
            testChannel, unsupportedProvider, request, "responses"
        );

        // 验证结果 - 应该返回错误Flux
        assertNotNull(result);
        Exception exception = assertThrows(RuntimeException.class, () -> {
            result.blockFirst();
        });
        assertTrue(exception.getMessage().contains("does not support Responses API"));
    }

    @Test
    void testCallOpenAIResponses_ParallelToolCalls() throws Exception {
        // 准备包含并行工具调用的请求数据
        JsonNode request = objectMapper.readTree(
            "{"
              + "\"model\":\"gpt-4.1\","
              + "\"input\":[{\"role\":\"user\",\"content\":\"Get weather for Tokyo and Paris\"}],"
              + "\"tools\":[{"
              + "  \"type\":\"function\","
              + "  \"function\":{"
              + "    \"name\":\"get_weather\","
              + "    \"parameters\":{"
              + "      \"type\":\"object\","
              + "      \"properties\":{"
              + "        \"location\":{\"type\":\"string\"}"
              + "      }"
              + "    }"
              + "  }"
              + "}],"
              + "\"parallel_tool_calls\":true"
            + "}"
        );

        // 准备并行工具调用响应
        String parallelResponse = "{"
            + "\"id\":\"resp_parallel_123\","
            + "\"object\":\"response\","
            + "\"output\":[{"
            + "  \"role\":\"assistant\","
            + "  \"tool_calls\":[{"
            + "    \"id\":\"call_1\","
            + "    \"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"location\\\":\\\"Tokyo\\\"}\"}"
            + "  },{"
            + "    \"id\":\"call_2\","
            + "    \"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"location\\\":\\\"Paris\\\"}\"}"
            + "  }]"
            + "}]"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.parallel_tool_calls").value(true))
            .andRespond(withSuccess(parallelResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "responses"
        );

        // 验证结果
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getResponse().contains("Tokyo"));
        assertTrue(response.getResponse().contains("Paris"));
    }
}
