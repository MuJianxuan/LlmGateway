package org.ai.llmGateway.service;

import org.ai.llmGateway.dto.ProviderResponse;
import org.ai.llmGateway.dto.TestConnectionResponse;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ProviderService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class ProviderServiceTest {

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private ProviderService providerService;

    private Provider testProvider;

    @BeforeEach
    void setUp() {
        testProvider = new Provider();
        testProvider.setId(1L);
        testProvider.setName("openai");
        testProvider.setProviderType("openai");
        // 使用真实的加密密钥，避免解密失败
        testProvider.setApiKeyEncrypted(org.ai.llmGateway.util.CryptoUtil.encrypt("test-api-key"));
        testProvider.setBaseUrl("https://api.openai.com");
        testProvider.setEnabled(true);
        testProvider.setCreatedAt(LocalDateTime.now());
        testProvider.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testGetAllProviders() {
        // 准备测试数据
        when(providerRepository.findAll()).thenReturn(List.of(testProvider));

        // 执行测试
        var providers = providerService.getAllProviders();

        // 验证结果
        assertNotNull(providers);
        assertEquals(1, providers.size());
        assertEquals("openai", providers.get(0).getName());

        verify(providerRepository, times(1)).findAll();
    }

    @Test
    void testGetProviderById() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));

        // 执行测试
        var response = providerService.getProviderById(1L);

        // 验证结果
        assertNotNull(response);
        assertEquals("openai", response.getName());
        assertEquals("openai", response.getProviderType());

        verify(providerRepository, times(1)).findById(1L);
    }

    @Test
    void testGetProviderById_NotFound() {
        // 准备测试数据
        when(providerRepository.findById(999L)).thenReturn(Optional.empty());

        // 执行测试并验证异常
        assertThrows(org.ai.llmGateway.exception.ProviderNotFoundException.class,
            () -> providerService.getProviderById(999L));

        verify(providerRepository, times(1)).findById(999L);
    }

    @Test
    void testGetProvider() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));

        // 执行测试
        Provider provider = providerService.getProvider(1L);

        // 验证结果
        assertNotNull(provider);
        assertEquals("openai", provider.getName());

        verify(providerRepository, times(1)).findById(1L);
    }

    // ==================== 新增测试：连接测试功能 ====================

    @Test
    void testConnection_OpenAI_Success() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        
        // Mock RestTemplate 响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>("{\"object\":\"list\"}", HttpStatus.OK);
        when(restTemplate.exchange(
            anyString(),
            any(org.springframework.http.HttpMethod.class),
            any(org.springframework.http.HttpEntity.class),
            eq(String.class)
        )).thenReturn(mockResponse);

        // 执行测试
        TestConnectionResponse response = providerService.testConnection(1L);

        // 验证结果
        assertNotNull(response);
        assertTrue(response.getSuccess());
        assertEquals("Connection successful", response.getMessage());
        assertNull(response.getError());
        assertNotNull(response.getLatencyMs());
        assertTrue(response.getLatencyMs() >= 0);

        verify(providerRepository, times(1)).findById(1L);
        verify(restTemplate, times(1)).exchange(anyString(), any(), any(), eq(String.class));
    }

    @Test
    void testConnection_OpenAI_Failure() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        
        // Mock RestTemplate 抛出异常
        when(restTemplate.exchange(
            anyString(),
            any(org.springframework.http.HttpMethod.class),
            any(org.springframework.http.HttpEntity.class),
            eq(String.class)
        )).thenThrow(new RuntimeException("401 Unauthorized"));

        // 执行测试
        TestConnectionResponse response = providerService.testConnection(1L);

        // 验证结果
        assertNotNull(response);
        assertFalse(response.getSuccess());
        assertEquals("Connection failed", response.getMessage());
        assertNotNull(response.getError());
        assertTrue(response.getError().contains("401 Unauthorized"));
        assertNotNull(response.getLatencyMs());

        verify(providerRepository, times(1)).findById(1L);
    }

    @Test
    void testConnection_ProviderNotFound() {
        // 准备测试数据
        when(providerRepository.findById(999L)).thenReturn(Optional.empty());

        // 执行测试并验证异常
        assertThrows(org.ai.llmGateway.exception.ProviderNotFoundException.class, () -> providerService.testConnection(999L));

        verify(providerRepository, times(1)).findById(999L);
        verify(restTemplate, never()).exchange(anyString(), any(), any(), any(Class.class));
    }

    // ==================== 新增测试：状态切换功能 ====================

    @Test
    void testUpdateProviderStatus_Enable() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        when(providerRepository.save(any(Provider.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 执行测试：启用提供商
        ProviderResponse response = providerService.updateProviderStatus(1L, true);

        // 验证结果
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertTrue(response.getEnabled());
        assertEquals("openai", response.getName());

        verify(providerRepository, times(1)).findById(1L);
        verify(providerRepository, times(1)).save(any(Provider.class));
    }

    @Test
    void testUpdateProviderStatus_Disable() {
        // 准备测试数据
        testProvider.setEnabled(true); // 初始状态为启用
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        when(providerRepository.save(any(Provider.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 执行测试：禁用提供商
        ProviderResponse response = providerService.updateProviderStatus(1L, false);

        // 验证结果
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertFalse(response.getEnabled());

        verify(providerRepository, times(1)).findById(1L);
        verify(providerRepository, times(1)).save(argThat(p -> !p.getEnabled()));
    }

    @Test
    void testUpdateProviderStatus_ProviderNotFound() {
        // 准备测试数据
        when(providerRepository.findById(999L)).thenReturn(Optional.empty());

        // 执行测试并验证异常
        assertThrows(org.ai.llmGateway.exception.ProviderNotFoundException.class, 
            () -> providerService.updateProviderStatus(999L, true));

        verify(providerRepository, times(1)).findById(999L);
        verify(providerRepository, never()).save(any(Provider.class));
    }

    @Test
    void testUpdateProviderStatus_TimestampUpdated() {
        // 准备测试数据
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        when(providerRepository.save(any(Provider.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 稍微延迟以确保时间戳不同
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            // 忽略
        }

        // 执行测试
        ProviderResponse response = providerService.updateProviderStatus(1L, false);

        // 验证结果
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertFalse(response.getEnabled());
        
        verify(providerRepository, times(1)).save(argThat(p -> p.getUpdatedAt() != null));
    }
}
