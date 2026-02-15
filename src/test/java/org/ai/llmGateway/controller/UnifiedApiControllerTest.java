package org.ai.llmGateway.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.entity.RequestLog;
import org.ai.llmGateway.repository.RequestLogRepository;
import org.ai.llmGateway.service.ApiKeyService;
import org.ai.llmGateway.service.ChannelService;
import org.ai.llmGateway.service.LlmProviderService;
import org.ai.llmGateway.service.MonitorService;
import org.ai.llmGateway.service.ProviderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UnifiedApiController 测试类
 * 验证请求日志和响应日志的收集功能
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UnifiedApiControllerTest {

    @Mock
    private ApiKeyService apiKeyService;

    @Mock
    private ChannelService channelService;

    @Mock
    private ProviderService providerService;

    @Mock
    private MonitorService monitorService;

    @Mock
    private LlmProviderService llmProviderService;

    @Mock
    private RequestLogRepository requestLogRepository;

    @InjectMocks
    private UnifiedApiController controller;

    @Captor
    private ArgumentCaptor<RequestLog> logCaptor;

    private ObjectMapper objectMapper;
    private JsonNode mockRequestBody;
    private ApiKey mockApiKey;
    private Channel mockChannel;
    private Provider mockProvider;

    @BeforeEach
    void setUp() throws Exception {
        objectMapper = new ObjectMapper();
        controller = new UnifiedApiController(
            apiKeyService,
            channelService,
            providerService,
            null, // modelService
            monitorService,
            llmProviderService,
            objectMapper,
            null  // streamLogCollector
        );

        // 构造测试数据
        mockRequestBody = objectMapper.readTree("{\"model\": \"gpt-4\", \"messages\": [{\"role\": \"user\", \"content\": \"Hello\"}]}");

        mockApiKey = new ApiKey();
        mockApiKey.setId(1L);
        mockApiKey.setName("test-api-key");

        mockChannel = new Channel();
        mockChannel.setId(1L);
        mockChannel.setProviderId(1L);
        mockChannel.setModelName("gpt-4");

        mockProvider = new Provider();
        mockProvider.setId(1L);
        mockProvider.setProviderType("openai");
    }

    @Test
    void handleNonStreamRequest_success_shouldLogResponseBody() throws Exception {
        // 准备 - 模拟成功的LLM响应
        String mockResponse = "{\"id\":\"chatcmpl-123\",\"object\":\"chat.completion\",\"created\":1234567890,\"model\":\"gpt-4\",\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"Hello! How can I help you?\"},\"finish_reason\":\"stop\"}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":15,\"total_tokens\":25}}";

        LlmProviderService.LlmResponse llmResponse = new LlmProviderService.LlmResponse(
            true, mockResponse, 200, 25
        );

        when(apiKeyService.authenticate(anyString())).thenReturn(mockApiKey);
        when(channelService.getChannelByModelAlias(anyString())).thenReturn(mockChannel);
        when(providerService.getProvider(anyLong())).thenReturn(mockProvider);
        when(llmProviderService.callLlm(any(), any(), any(), anyString())).thenReturn(llmResponse);

        // 执行
        Object rawResponse = controller.handleOpenAIChatCompletions(
            mockRequestBody,
            "Bearer test-key",
            null
        );
        ResponseEntity<?> response = (ResponseEntity<?>) rawResponse;

        // 验证 - 响应成功
        assertEquals(HttpStatus.OK, response.getStatusCode());

        // 验证 - 日志被记录且包含响应体
        verify(monitorService, times(1)).logRequest(logCaptor.capture());
        RequestLog loggedRequest = logCaptor.getValue();

        assertNotNull(loggedRequest.getResponseBody(), "响应体不应该为NULL");
        assertTrue(loggedRequest.getResponseBody().contains("chatcmpl-123"), "响应体应包含原始响应");
        assertEquals(200, loggedRequest.getStatusCode(), "状态码应为200");
        assertEquals(25, loggedRequest.getTokenCount(), "Token数应匹配");
        assertNull(loggedRequest.getErrorMessage(), "成功请求不应有错误信息");
    }

    @Test
    void handleNonStreamRequest_failure_shouldLogResponseBodyAndError() throws Exception {
        // 准备 - 模拟失败的LLM响应
        String mockErrorResponse = "{\"error\":{\"type\":\"authentication_error\",\"message\":\"Invalid API key\"}}";

        LlmProviderService.LlmResponse llmResponse = new LlmProviderService.LlmResponse(
            false, mockErrorResponse, 401, null
        );

        when(apiKeyService.authenticate(anyString())).thenReturn(mockApiKey);
        when(channelService.getChannelByModelAlias(anyString())).thenReturn(mockChannel);
        when(providerService.getProvider(anyLong())).thenReturn(mockProvider);
        when(llmProviderService.callLlm(any(), any(), any(), anyString())).thenReturn(llmResponse);

        // 执行
        Object rawResponse = controller.handleOpenAIChatCompletions(
            mockRequestBody,
            "Bearer test-key",
            null
        );
        ResponseEntity<?> response = (ResponseEntity<?>) rawResponse;

        // 验证 - 响应401错误
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());

        // 验证 - 日志被记录且包含响应体和错误信息
        verify(monitorService, times(1)).logRequest(logCaptor.capture());
        RequestLog loggedRequest = logCaptor.getValue();

        assertNotNull(loggedRequest.getResponseBody(), "即使失败，响应体也不应为NULL");
        assertEquals(401, loggedRequest.getStatusCode(), "状态码应为401");
        assertNotNull(loggedRequest.getErrorMessage(), "失败请求应有错误信息");
    }

    @Test
    void truncateResponse_shouldTruncateLargeResponse() {
        // 准备 - 构造大于1MB的响应
        StringBuilder largeResponse = new StringBuilder();
        for (int i = 0; i < 1024 * 1024 + 100; i++) {
            largeResponse.append("x");
        }
        String largeResponseStr = largeResponse.toString();

        // 执行 - 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = UnifiedApiController.class.getDeclaredMethod(
                "truncateResponse", String.class);
            method.setAccessible(true);

            String truncated = (String) method.invoke(controller, largeResponseStr);

            // 验证
            assertEquals(1024 * 1024, truncated.length(), "截断后应为1MB");
            assertTrue(truncated.endsWith("xxxxxxxx"), "截断后的内容应完整");
        } catch (Exception e) {
            fail("反射调用失败: " + e.getMessage());
        }
    }

    @Test
    void truncateResponse_shouldReturnSmallResponseAsIs() throws Exception {
        String smallResponse = "{\"test\": \"small response\"}";

        java.lang.reflect.Method method = UnifiedApiController.class.getDeclaredMethod(
            "truncateResponse", String.class);
        method.setAccessible(true);

        String result = (String) method.invoke(controller, smallResponse);

        assertEquals(smallResponse, result, "小响应不应被修改");
    }

    @Test
    void truncateResponse_shouldHandleNullInput() throws Exception {
        java.lang.reflect.Method method = UnifiedApiController.class.getDeclaredMethod(
            "truncateResponse", String.class);
        method.setAccessible(true);

        String result = (String) method.invoke(controller, (String) null);

        assertNull(result, "null输入应返回null");
    }
}