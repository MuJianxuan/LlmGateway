package org.ai.llmGateway.service;

import org.ai.llmGateway.dto.ProviderModel;
import org.ai.llmGateway.dto.SyncModelsResponse;
import org.ai.llmGateway.entity.Model;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.exception.ProviderNotFoundException;
import org.ai.llmGateway.repository.ModelRepository;
import org.ai.llmGateway.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * ModelService 单元测试
 * 测试增量同步逻辑
 */
@ExtendWith(MockitoExtension.class)
class ModelServiceTest {

    @Mock
    private ModelRepository modelRepository;

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private LlmProviderService llmProviderService;

    @InjectMocks
    private ModelService modelService;

    private Provider testProvider;

    @BeforeEach
    void setUp() {
        testProvider = new Provider();
        testProvider.setId(1L);
        testProvider.setName("OpenAI");
        testProvider.setProviderType("openai");
        testProvider.setApiKeyEncrypted("encrypted-key");
        testProvider.setBaseUrl("https://api.openai.com/v1");
        testProvider.setEnabled(true);
    }

    @Test
    void syncModelsFromProvider_WhenProviderNotFound_ThrowsException() {
        // Arrange
        when(providerRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ProviderNotFoundException.class, () -> {
            modelService.syncModelsFromProvider(1L);
        });
    }

    @Test
    void syncModelsFromProvider_WithNewModels_InsertsAllModels() {
        // Arrange
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        
        List<ProviderModel> providerModels = Arrays.asList(
            createProviderModel("gpt-4", "GPT-4", 8192, "GPT-4 model"),
            createProviderModel("gpt-3.5-turbo", "GPT-3.5 Turbo", 4096, "GPT-3.5 model")
        );
        when(llmProviderService.fetchModels(testProvider)).thenReturn(providerModels);
        
        when(modelRepository.findByProviderId(1L)).thenReturn(Collections.emptyList());
        when(modelRepository.saveAll(any(List.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        SyncModelsResponse response = modelService.syncModelsFromProvider(1L);

        // Assert
        assertTrue(response.getSuccess());
        assertEquals(2, response.getTotalModels());
        assertEquals(2, response.getSyncedModels());
        assertEquals(0, response.getDeletedModels());
        
        verify(modelRepository, times(1)).saveAll(argThat(models -> {
            List<Model> modelList = (List<Model>) models;
            return modelList.size() == 2 && 
                   modelList.stream().allMatch(m -> m.getEnabled().equals(true));
        }));
    }

    @Test
    void syncModelsFromProvider_WithExistingModels_PreservesEnabledStatus() {
        // Arrange
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        
        // 现有模型：gpt-4 禁用，gpt-3.5-turbo 启用
        Model existingGpt4 = Model.builder()
            .id(1L)
            .providerId(1L)
            .providerName("OpenAI")
            .modelId("gpt-4")
            .displayName("GPT-4")
            .enabled(false) // 已禁用
            .build();
        
        Model existingGpt35 = Model.builder()
            .id(2L)
            .providerId(1L)
            .providerName("OpenAI")
            .modelId("gpt-3.5-turbo")
            .displayName("GPT-3.5 Turbo")
            .enabled(true) // 已启用
            .build();
        
        when(modelRepository.findByProviderId(1L)).thenReturn(Arrays.asList(existingGpt4, existingGpt35));
        
        // 提供商返回的模型（更新了元数据）
        List<ProviderModel> providerModels = Arrays.asList(
            createProviderModel("gpt-4", "GPT-4", 128000, "Updated GPT-4"), // 更新了上下文长度
            createProviderModel("gpt-3.5-turbo", "GPT-3.5 Turbo", 16385, "Updated GPT-3.5")
        );
        when(llmProviderService.fetchModels(testProvider)).thenReturn(providerModels);
        
        when(modelRepository.saveAll(any(List.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        SyncModelsResponse response = modelService.syncModelsFromProvider(1L);

        // Assert
        assertTrue(response.getSuccess());
        assertEquals(2, response.getTotalModels());
        assertEquals(2, response.getSyncedModels());
        assertEquals(0, response.getDeletedModels());
        
        verify(modelRepository, times(1)).saveAll(argThat(models -> {
            List<Model> modelList = (List<Model>) models;
            if (modelList.size() != 2) return false;
            
            // 验证保留了原有的 enabled 状态
            Model gpt4 = modelList.stream().filter(m -> m.getModelId().equals("gpt-4")).findFirst().orElse(null);
            Model gpt35 = modelList.stream().filter(m -> m.getModelId().equals("gpt-3.5-turbo")).findFirst().orElse(null);
            
            return gpt4 != null && gpt4.getEnabled().equals(false) && 
                   gpt35 != null && gpt35.getEnabled().equals(true) &&
                   gpt4.getContextLength() == 128000 && // 验证元数据已更新
                   gpt35.getContextLength() == 16385;
        }));
    }

    @Test
    void syncModelsFromProvider_WithMixedOperations_InsertsUpdatesAndDeletes() {
        // Arrange
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        
        // 现有模型：gpt-4, gpt-3.5-turbo, text-davinci-003
        Model existingGpt4 = Model.builder()
            .id(1L)
            .providerId(1L)
            .modelId("gpt-4")
            .enabled(true)
            .build();
        
        Model existingGpt35 = Model.builder()
            .id(2L)
            .providerId(1L)
            .modelId("gpt-3.5-turbo")
            .enabled(false)
            .build();
        
        Model existingTextDavinci = Model.builder()
            .id(3L)
            .providerId(1L)
            .modelId("text-davinci-003")
            .enabled(true)
            .build();
        
        when(modelRepository.findByProviderId(1L)).thenReturn(Arrays.asList(existingGpt4, existingGpt35, existingTextDavinci));
        
        // 提供商返回：gpt-4（更新）, gpt-3.5-turbo（更新）, gpt-4-turbo（新增）
        // text-davinci-003 已被提供商删除
        List<ProviderModel> providerModels = Arrays.asList(
            createProviderModel("gpt-4", "GPT-4", 128000, "Updated"),
            createProviderModel("gpt-3.5-turbo", "GPT-3.5 Turbo", 16385, "Updated"),
            createProviderModel("gpt-4-turbo", "GPT-4 Turbo", 128000, "New model")
        );
        when(llmProviderService.fetchModels(testProvider)).thenReturn(providerModels);
        
        when(modelRepository.saveAll(any(List.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(modelRepository).deleteAll(any(List.class));

        // Act
        SyncModelsResponse response = modelService.syncModelsFromProvider(1L);

        // Assert
        assertTrue(response.getSuccess());
        assertEquals(3, response.getTotalModels());
        assertEquals(3, response.getSyncedModels()); // 2更新 + 1新增
        assertEquals(1, response.getDeletedModels()); // 1删除
        
        // 验证 saveAll 被调用（更新和插入）
        verify(modelRepository, times(1)).saveAll(argThat(models -> {
            List<Model> modelList = (List<Model>) models;
            return modelList.size() == 3;
        }));
        
        // 验证 deleteAll 被调用（删除text-davinci-003）
        verify(modelRepository, times(1)).deleteAll(argThat(models -> {
            List<Model> modelList = (List<Model>) models;
            return modelList.size() == 1 && 
                   modelList.get(0).getModelId().equals("text-davinci-003");
        }));
    }

    @Test
    void syncModelsFromProvider_WhenProviderApiFails_ReturnsErrorResponse() {
        // Arrange
        when(providerRepository.findById(1L)).thenReturn(Optional.of(testProvider));
        when(llmProviderService.fetchModels(testProvider)).thenThrow(new RuntimeException("API Error"));

        // Act
        SyncModelsResponse response = modelService.syncModelsFromProvider(1L);

        // Assert
        assertFalse(response.getSuccess());
        assertEquals("API Error", response.getErrorMessage());
        assertEquals(0, response.getTotalModels());
        assertEquals(0, response.getSyncedModels());
    }

    private ProviderModel createProviderModel(String id, String displayName, int contextLength, String description) {
        return ProviderModel.builder()
            .id(id)
            .displayName(displayName)
            .contextLength(contextLength)
            .description(description)
            .build();
    }
}
