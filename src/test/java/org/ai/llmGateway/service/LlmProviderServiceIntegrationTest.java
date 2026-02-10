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

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/**
 * LlmProviderService 集成测试
 * 使用MockRestServiceServer模拟外部LLM API，测试完整的HTTP调用流程
 */
class LlmProviderServiceIntegrationTest {

    private LlmProviderService llmProviderService;
    private RestTemplate restTemplate;
    private ObjectMapper objectMapper;
    private MockRestServiceServer mockServer;

    private Provider openaiProvider;
    private Provider anthropicProvider;
    private Channel testChannel;

    @BeforeEach
    void setUp() throws Exception {
        // 创建RestTemplate和ObjectMapper
        restTemplate = new RestTemplate();
        objectMapper = new ObjectMapper();
        llmProviderService = new LlmProviderService(restTemplate, WebClient.builder(), objectMapper);

        // 初始化MockRestServiceServer
        mockServer = MockRestServiceServer.createServer(restTemplate);

        // 创建OpenAI Provider（使用真实的加密流程）
        openaiProvider = new Provider();
        openaiProvider.setId(1L);
        openaiProvider.setName("openai");
        openaiProvider.setProviderType("openai");
        openaiProvider.setBaseUrl("https://api.openai.com");
        String openaiKey = "sk-test-openai-key";
        openaiProvider.setApiKeyEncrypted(CryptoUtil.encrypt(openaiKey));
        openaiProvider.setEnabled(true);

        // 创建Anthropic Provider
        anthropicProvider = new Provider();
        anthropicProvider.setId(2L);
        anthropicProvider.setName("anthropic");
        anthropicProvider.setProviderType("anthropic");
        anthropicProvider.setBaseUrl("https://api.anthropic.com");
        String anthropicKey = "sk-ant-test-key";
        anthropicProvider.setApiKeyEncrypted(CryptoUtil.encrypt(anthropicKey));
        anthropicProvider.setEnabled(true);

        // 创建测试Channel
        testChannel = new Channel();
        testChannel.setId(1L);
        testChannel.setName("gpt4-channel");
        testChannel.setProviderId(1L);
        testChannel.setModelAlias("gpt-4");
        testChannel.setModelName("gpt-4");
        testChannel.setEnabled(true);
        testChannel.setCreatedAt(LocalDateTime.now());
    }

    @AfterEach
    void tearDown() {
        mockServer.verify();
    }

    @Test
    void testCallOpenAI_Success() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello!\"}]}"
        );

        // 准备模拟响应
        String successResponse = "{"
            + "\"id\":\"chatcmpl-abc123\","
            + "\"object\":\"chat.completion\","
            + "\"created\":1699000000,"
            + "\"model\":\"gpt-4\","
            + "\"choices\":[{"
            + "  \"index\":0,"
            + "  \"message\":{\"role\":\"assistant\",\"content\":\"Hello! How can I help you?\"},"
            + "  \"finish_reason\":\"stop\""
            + "}],"
            + "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":20,\"total_tokens\":30}"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer sk-test-openai-key"))
            .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.model").value("gpt-4"))
            .andExpect(jsonPath("$.messages[0].content").value("Hello!"))
            .andRespond(withSuccess(successResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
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
    void testCallOpenAI_Unauthorized() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        String errorResponse = "{"
            + "\"error\":{"
            + "  \"message\":\"Invalid API key\","
            + "  \"type\":\"invalid_request_error\","
            + "  \"code\":\"invalid_api_key\""
            + "}"
            + "}";

        // 设置期望 - 使用401状态码
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED)
                .body(errorResponse)
                .contentType(MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "401 should result in failure due to exception");
        assertEquals(500, response.getStatusCode());
        assertNotNull(response.getError());
    }

    @Test
    void testCallOpenAI_RateLimitError() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        String errorResponse = "{"
            + "\"error\":{"
            + "  \"message\":\"Rate limit exceeded\","
            + "  \"type\":\"rate_limit_error\""
            + "}"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS)
                .body(errorResponse)
                .contentType(MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "429 should result in failure due to exception");
        assertEquals(500, response.getStatusCode());
        assertNotNull(response.getError());
    }

    @Test
    void testCallAnthropic_Success() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"claude-3-5-sonnet\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello!\"}]}"
        );

        // 准备模拟响应
        String successResponse = "{"
            + "\"id\":\"msg-abc123\","
            + "\"type\":\"message\","
            + "\"role\":\"assistant\","
            + "\"content\":[{\"type\":\"text\",\"text\":\"Hello! How can I help you?\"}],"
            + "\"model\":\"claude-3-5-sonnet\","
            + "\"stop_reason\":\"end_turn\","
            + "\"usage\":{\"input_tokens\":10,\"output_tokens\":20,\"total_tokens\":30}"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.anthropic.com/v1/messages"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("x-api-key", "sk-ant-test-key"))
            .andExpect(header("anthropic-version", "2023-06-01"))
            .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.model").exists())
            .andRespond(withSuccess(successResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, anthropicProvider, request, "anthropic"
        );

        // 验证结果
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals(200, response.getStatusCode());
        assertNotNull(response.getResponse());
        assertTrue(response.getResponse().contains("Hello! How can I help you?"));
        assertEquals(30, response.getTokenCount());
    }

    @Test
    void testCallAnthropic_InvalidRequest() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"claude-3-5-sonnet\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        String errorResponse = "{"
            + "\"type\":\"error\","
            + "\"error\":{"
            + "  \"type\":\"invalid_request_error\","
            + "  \"message\":\"Invalid request\""
            + "}"
            + "}";

        // 设置期望
        mockServer.expect(requestTo("https://api.anthropic.com/v1/messages"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withBadRequest().body(errorResponse));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, anthropicProvider, request, "anthropic"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "400 should result in failure due to exception");
        assertEquals(500, response.getStatusCode());
        assertNotNull(response.getError());
    }

    @Test
    void testCallOpenAI_NetworkError() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        // 模拟网络超时
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withException(new java.net.SocketTimeoutException("Connection timed out")));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "Network errors should result in failure");
        assertEquals(500, response.getStatusCode());
        assertNotNull(response.getError());
        assertTrue(response.getError().contains("Connection timed out") 
            || response.getError().contains("Failed to call LLM"));
    }

    @Test
    void testCallOpenAI_ServerError() throws Exception {
        // 准备请求数据
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello\"}]}"
        );

        String errorResponse = "{"
            + "\"error\":{"
            + "  \"message\":\"Internal server error\","
            + "  \"type\":\"server_error\""
            + "}"
            + "}";

        // 设置期望 - 返回500错误
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withServerError().body(errorResponse));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
        );

        // 验证结果
        assertNotNull(response);
        assertFalse(response.isSuccess(), "500 server error should result in failure due to exception");
        assertEquals(500, response.getStatusCode());
        assertNotNull(response.getError());
    }

    @Test
    void testCallOpenAI_VerifyRequestHeaders() throws Exception {
        // 测试HTTP请求头的完整性
        ObjectMapper realMapper = new ObjectMapper();
        JsonNode request = realMapper.readTree(
            "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"Test\"}]}"
        );

        String successResponse = "{"
            + "\"id\":\"test-123\","
            + "\"choices\":[{\"message\":{\"content\":\"OK\"},\"finish_reason\":\"stop\"}],"
            + "\"usage\":{\"total_tokens\":5}"
            + "}";

        // 详细验证请求头
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer sk-test-openai-key"))
            .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.model").value("gpt-4"))
            .andExpect(jsonPath("$.messages[0].role").value("user"))
            .andExpect(jsonPath("$.messages[0].content").value("Test"))
            .andRespond(withSuccess(successResponse, MediaType.APPLICATION_JSON));

        // 执行调用
        LlmProviderService.LlmResponse response = llmProviderService.callLlm(
            testChannel, openaiProvider, request, "openai"
        );

        // 验证
        assertTrue(response.isSuccess());
        assertEquals(200, response.getStatusCode());
    }
}
