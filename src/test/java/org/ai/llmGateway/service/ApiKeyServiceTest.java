package org.ai.llmGateway.service;

import org.ai.llmGateway.dto.CreateApiKeyRequest;
import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.exception.ApiKeyNotFoundException;
import org.ai.llmGateway.repository.ApiKeyRepository;
import org.ai.llmGateway.repository.RequestLogRepository;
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
 * ApiKeyService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private RequestLogRepository requestLogRepository;

    @InjectMocks
    private ApiKeyService apiKeyService;

    private ApiKey testApiKey;

    @BeforeEach
    void setUp() {
        testApiKey = new ApiKey();
        testApiKey.setId(1L);
        testApiKey.setName("test-key");
        testApiKey.setKeyHash("lgw_test_hash");
        testApiKey.setEnabled(true);
        testApiKey.setRateLimitRpm(100);
        testApiKey.setRateLimitRpd(10000);
        testApiKey.setCreatedAt(LocalDateTime.now());
        testApiKey.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testGetAllApiKeys() {
        when(apiKeyRepository.findAll()).thenReturn(List.of(testApiKey));

        var apiKeys = apiKeyService.getAllApiKeys();

        assertNotNull(apiKeys);
        assertEquals(1, apiKeys.size());
        assertEquals("test-key", apiKeys.get(0).getName());

        verify(apiKeyRepository, times(1)).findAll();
    }

    @Test
    void testGetApiKeyWithStats() {
        when(apiKeyRepository.findById(1L)).thenReturn(Optional.of(testApiKey));
        when(requestLogRepository.countByApiKeyAndTime(eq(1L), any(), any())).thenReturn(100L);
        when(requestLogRepository.sumTokensByApiKeyAndTime(eq(1L), any(), any())).thenReturn(50000L);

        var response = apiKeyService.getApiKeyWithStats(1L);

        assertNotNull(response);
        assertEquals("test-key", response.getName());
        assertEquals(100L, response.getTodayRequestCount());
        assertEquals(50000L, response.getTodayTokenCount());

        verify(apiKeyRepository, times(1)).findById(1L);
    }

    @Test
    void testGetApiKeyWithStats_NotFound() {
        when(apiKeyRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ApiKeyNotFoundException.class,
            () -> apiKeyService.getApiKeyWithStats(999L));

        verify(apiKeyRepository, times(1)).findById(999L);
    }

    @Test
    void testCreateApiKey() {
        CreateApiKeyRequest request = new CreateApiKeyRequest();
        request.setName("new-key");
        request.setRateLimitRpm(200);

        ApiKey newApiKey = new ApiKey();
        newApiKey.setId(2L);
        newApiKey.setKeyHash("lgw_new_hash");
        newApiKey.setName("new-key");
        newApiKey.setRateLimitRpm(200);
        newApiKey.setEnabled(true);

        when(apiKeyRepository.save(any(ApiKey.class))).thenReturn(newApiKey);

        var result = apiKeyService.createApiKey(request);

        assertNotNull(result);
        assertEquals("new-key", result.getName());
        assertEquals(200, result.getRateLimitRpm());
        assertTrue(result.getEnabled());

        verify(apiKeyRepository, times(1)).save(any(ApiKey.class));
    }

    @Test
    void testDeleteApiKey() {
        when(apiKeyRepository.existsById(1L)).thenReturn(true);
        doNothing().when(apiKeyRepository).deleteById(1L);

        assertDoesNotThrow(() -> apiKeyService.deleteApiKey(1L));

        verify(apiKeyRepository, times(1)).existsById(1L);
        verify(apiKeyRepository, times(1)).deleteById(1L);
    }

    @Test
    void testDeleteApiKey_NotFound() {
        when(apiKeyRepository.existsById(999L)).thenReturn(false);

        assertThrows(ApiKeyNotFoundException.class,
            () -> apiKeyService.deleteApiKey(999L));

        verify(apiKeyRepository, times(1)).existsById(999L);
        verify(apiKeyRepository, never()).deleteById(any());
    }

    @Test
    void testToggleApiKey_Enable() {
        when(apiKeyRepository.findById(1L)).thenReturn(Optional.of(testApiKey));
        when(apiKeyRepository.save(any(ApiKey.class))).thenReturn(testApiKey);

        var result = apiKeyService.toggleApiKey(1L, true);

        assertNotNull(result);
        assertTrue(result.getEnabled());

        verify(apiKeyRepository, times(1)).findById(1L);
        verify(apiKeyRepository, times(1)).save(testApiKey);
    }

    @Test
    void testToggleApiKey_Disable() {
        testApiKey.setEnabled(true);
        when(apiKeyRepository.findById(1L)).thenReturn(Optional.of(testApiKey));
        when(apiKeyRepository.save(any(ApiKey.class))).thenReturn(testApiKey);

        var result = apiKeyService.toggleApiKey(1L, false);

        assertNotNull(result);
        assertFalse(result.getEnabled());

        verify(apiKeyRepository, times(1)).findById(1L);
        verify(apiKeyRepository, times(1)).save(testApiKey);
    }

    @Test
    void testValidateApiKey_Valid() {
        when(apiKeyRepository.findByKeyHash("lgw_test_hash")).thenReturn(Optional.of(testApiKey));

        var result = apiKeyService.validateApiKey("lgw_test_hash");

        assertNotNull(result);
        assertEquals("test-key", result.getName());
        assertTrue(result.getEnabled());

        verify(apiKeyRepository, times(1)).findByKeyHash("lgw_test_hash");
    }

    @Test
    void testValidateApiKey_NotFound() {
        when(apiKeyRepository.findByKeyHash("invalid_hash")).thenReturn(Optional.empty());

        var result = apiKeyService.validateApiKey("invalid_hash");

        assertNull(result);

        verify(apiKeyRepository, times(1)).findByKeyHash("invalid_hash");
    }

    @Test
    void testValidateApiKey_Disabled() {
        testApiKey.setEnabled(false);
        when(apiKeyRepository.findByKeyHash("lgw_test_hash")).thenReturn(Optional.of(testApiKey));

        var result = apiKeyService.validateApiKey("lgw_test_hash");

        assertNull(result);

        verify(apiKeyRepository, times(1)).findByKeyHash("lgw_test_hash");
    }

    @Test
    void testAuthenticate_MissingHeader() {
        assertThrows(org.ai.llmGateway.exception.UnauthorizedException.class,
            () -> apiKeyService.authenticate(null));
    }

    @Test
    void testAuthenticate_InvalidFormat() {
        assertThrows(org.ai.llmGateway.exception.UnauthorizedException.class,
            () -> apiKeyService.authenticate("InvalidFormat"));
    }

    @Test
    void testAuthenticate_ValidKey() {
        when(apiKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.of(testApiKey));

        var result = apiKeyService.authenticate("Bearer lgw_test_key");

        assertNotNull(result);
        assertEquals("test-key", result.getName());

        verify(apiKeyRepository, times(1)).findByKeyHash(anyString());
    }

    @Test
    void testAuthenticate_InvalidKey() {
        when(apiKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.empty());

        assertThrows(org.ai.llmGateway.exception.UnauthorizedException.class,
            () -> apiKeyService.authenticate("Bearer invalid_key"));

        verify(apiKeyRepository, times(1)).findByKeyHash(anyString());
    }
}
