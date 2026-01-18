package org.ai.llmGateway.service;

import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    @InjectMocks
    private ProviderService providerService;

    private Provider testProvider;

    @BeforeEach
    void setUp() {
        testProvider = new Provider();
        testProvider.setId(1L);
        testProvider.setName("openai");
        testProvider.setProviderType("openai");
        testProvider.setApiKeyEncrypted("encrypted_key");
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
}
