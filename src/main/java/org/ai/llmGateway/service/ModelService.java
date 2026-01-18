package org.ai.llmGateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.Model;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.exception.ModelNotFoundException;
import org.ai.llmGateway.exception.ProviderNotFoundException;
import org.ai.llmGateway.repository.ModelRepository;
import org.ai.llmGateway.repository.ProviderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 模型管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelService {

    private final ModelRepository modelRepository;
    private final ProviderRepository providerRepository;
    private final LlmProviderService llmProviderService;

    /**
     * 从提供商API同步模型列表
     */
    @Transactional
    public SyncModelsResponse syncModelsFromProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
            .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + providerId));

        log.info("Starting model sync for provider: {}", provider.getName());

        try {
            // 调用提供商API获取模型列表
            List<ProviderModel> providerModels = llmProviderService.fetchModels(provider);

            // 删除旧模型
            modelRepository.deleteByProviderId(providerId);

            // 插入新模型
            List<Model> models = providerModels.stream()
                .map(pm -> {
                    Model model = new Model();
                    model.setProviderId(providerId);
                    model.setProviderName(provider.getName());
                    model.setModelId(pm.getId());
                    model.setDisplayName(pm.getDisplayName());
                    model.setContextLength(pm.getContextLength());
                    model.setDescription(pm.getDescription());
                    model.setEnabled(true);
                    model.setLastSyncedAt(LocalDateTime.now());
                    return model;
                })
                .collect(Collectors.toList());

            modelRepository.saveAll(models);

            log.info("Successfully synced {} models for provider: {}", 
                    models.size(), provider.getName());

            return SyncModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .totalModels(models.size())
                .syncedModels(models.size())
                .failedModels(0)
                .syncedAt(LocalDateTime.now())
                .success(true)
                .build();
                
        } catch (Exception e) {
            log.error("Failed to sync models for provider: {}", provider.getName(), e);

            return SyncModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .totalModels(0)
                .syncedModels(0)
                .failedModels(0)
                .syncedAt(LocalDateTime.now())
                .errorMessage(e.getMessage())
                .success(false)
                .build();
        }
    }

    /**
     * 获取指定提供商的可用模型列表
     */
    public List<ModelResponse> getModelsByProvider(Long providerId) {
        return modelRepository.findByProviderIdAndEnabledTrue(providerId)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    /**
     * 获取所有模型（供渠道创建时选择）
     */
    public List<ModelResponse> getAllModels() {
        return modelRepository.findAll()
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    /**
     * 批量同步所有启用的提供商
     */
    @Transactional
    public BatchSyncResponse syncAllProviders() {
        List<Provider> enabledProviders = providerRepository.findByEnabledTrue();

        List<SyncModelsResponse> results = enabledProviders.stream()
            .map(Provider::getId)
            .map(this::syncModelsFromProvider)
            .collect(Collectors.toList());

        long successCount = results.stream()
            .filter(SyncModelsResponse::getSuccess)
            .count();

        int totalModels = results.stream()
            .mapToInt(SyncModelsResponse::getTotalModels)
            .sum();

        return BatchSyncResponse.builder()
            .totalProviders(enabledProviders.size())
            .successProviders((int) successCount)
            .failedProviders(enabledProviders.size() - (int) successCount)
            .totalModels(totalModels)
            .completedAt(LocalDateTime.now())
            .results(results)
            .build();
    }

    /**
     * 启用/禁用模型
     */
    @Transactional
    public void toggleModel(Long modelId) {
        Model model = modelRepository.findById(modelId)
            .orElseThrow(() -> new ModelNotFoundException("Model not found with id: " + modelId));

        model.setEnabled(!model.getEnabled());
        modelRepository.save(model);
        
        log.info("Model {} toggled to {}", modelId, model.getEnabled());
    }

    /**
     * 删除指定提供商的所有模型
     */
    @Transactional
    public void deleteModelsByProvider(Long providerId) {
        modelRepository.deleteByProviderId(providerId);
        log.info("Deleted all models for provider: {}", providerId);
    }

    /**
     * 根据ID获取模型
     */
    public Model getModel(Long modelId) {
        return modelRepository.findById(modelId)
            .orElseThrow(() -> new ModelNotFoundException("Model not found with id: " + modelId));
    }

    private ModelResponse toResponse(Model model) {
        return ModelResponse.builder()
            .id(model.getId())
            .providerId(model.getProviderId())
            .providerName(model.getProviderName())
            .modelId(model.getModelId())
            .displayName(model.getDisplayName())
            .contextLength(model.getContextLength())
            .description(model.getDescription())
            .enabled(model.getEnabled())
            .lastSyncedAt(model.getLastSyncedAt())
            .createdAt(model.getCreatedAt())
            .build();
    }
}
