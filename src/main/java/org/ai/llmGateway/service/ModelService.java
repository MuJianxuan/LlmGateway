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
import java.util.*;
import java.util.function.Function;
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
     * 获取提供商的可用模型列表（含同步状态）
     * 用于同步选择弹窗显示
     */
    public ProviderModelsResponse getProviderModels(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
            .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + providerId));

        log.info("Fetching available models for provider: {}", provider.getName());

        try {
            // 1. 调用提供商API获取模型列表
            List<ProviderModel> providerModels = llmProviderService.fetchModels(provider);

            // 2. 查询数据库中已同步的模型
            List<Model> syncedModels = modelRepository.findByProviderId(providerId);
            Map<String, Model> syncedModelMap = syncedModels.stream()
                .collect(Collectors.toMap(Model::getModelId, Function.identity()));

            // 3. 合并数据，标记同步状态
            List<ModelSelectionItem> items = providerModels.stream()
                .map(pm -> {
                    Model synced = syncedModelMap.get(pm.getId());
                    return ModelSelectionItem.builder()
                        .modelId(pm.getId())
                        .displayName(pm.getDisplayName())
                        .contextLength(pm.getContextLength())
                        .synced(synced != null)
                        .enabled(synced != null ? synced.getEnabled() : null)
                        .lastSyncedAt(synced != null ? synced.getLastSyncedAt() : null)
                        .build();
                })
                .sorted(Comparator.comparing(ModelSelectionItem::getModelId))
                .collect(Collectors.toList());

            log.info("Retrieved {} models for provider: {} (synced: {})",
                    items.size(), provider.getName(),
                    items.stream().filter(ModelSelectionItem::getSynced).count());

            return ProviderModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .availableModels(items)
                .build();

        } catch (Exception e) {
            log.error("Failed to fetch models for provider: {}", provider.getName(), e);
            throw new RuntimeException("Failed to fetch models from provider: " + e.getMessage(), e);
        }
    }

    /**
     * 选择性同步模型（白名单删除模式）
     * - 选中的模型：更新或插入到数据库
     * - 未选中的模型：从数据库中删除
     */
    @Transactional
    public SyncModelsResponse syncSelectedModels(Long providerId, List<String> selectedModelIds) {
        Provider provider = providerRepository.findById(providerId)
            .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + providerId));

        log.info("Starting selective sync for provider: {} (selected models: {})",
                provider.getName(), selectedModelIds.size());

        try {
            // 1. 获取提供商API的完整模型列表
            List<ProviderModel> allProviderModels = llmProviderService.fetchModels(provider);
            Map<String, ProviderModel> providerModelMap = allProviderModels.stream()
                .collect(Collectors.toMap(ProviderModel::getId, Function.identity()));

            // 2. 查询现有模型
            List<Model> existingModels = modelRepository.findByProviderId(providerId);
            Map<String, Model> existingModelMap = existingModels.stream()
                .collect(Collectors.toMap(Model::getModelId, Function.identity()));

            // 3. 准备批量操作列表
            List<Model> modelsToUpdate = new ArrayList<>();
            List<Model> modelsToInsert = new ArrayList<>();
            List<Model> modelsToDelete = new ArrayList<>();

            Set<String> selectedSet = new HashSet<>(selectedModelIds);

            // 4. 处理选中的模型（更新或插入）
            for (String modelId : selectedModelIds) {
                ProviderModel pm = providerModelMap.get(modelId);
                if (pm == null) {
                    log.warn("Selected model not found in provider API: {}", modelId);
                    continue;
                }

                Model existing = existingModelMap.get(modelId);

                if (existing != null) {
                    // 模型已存在，更新元数据，保留enabled状态
                    existing.setDisplayName(pm.getDisplayName());
                    existing.setContextLength(pm.getContextLength());
                    existing.setDescription(pm.getDescription());
                    existing.setLastSyncedAt(LocalDateTime.now());
                    modelsToUpdate.add(existing);
                    log.debug("Updating existing model: {} (enabled={})", modelId, existing.getEnabled());
                } else {
                    // 新模型，插入并启用
                    Model newModel = Model.builder()
                        .providerId(providerId)
                        .providerName(provider.getName())
                        .modelId(pm.getId())
                        .displayName(pm.getDisplayName())
                        .contextLength(pm.getContextLength())
                        .description(pm.getDescription())
                        .enabled(true)
                        .lastSyncedAt(LocalDateTime.now())
                        .build();
                    modelsToInsert.add(newModel);
                    log.debug("Inserting new model: {}", modelId);
                }
            }

            // 5. 找出需要删除的模型（存在于数据库但未在选中列表中）
            modelsToDelete = existingModels.stream()
                .filter(m -> !selectedSet.contains(m.getModelId()))
                .collect(Collectors.toList());

            if (!modelsToDelete.isEmpty()) {
                log.info("Found {} models to delete for provider: {}",
                        modelsToDelete.size(), provider.getName());
            }

            // 6. 执行批量操作
            if (!modelsToUpdate.isEmpty()) {
                modelRepository.saveAll(modelsToUpdate);
                log.info("Updated {} models for provider: {}",
                        modelsToUpdate.size(), provider.getName());
            }

            if (!modelsToInsert.isEmpty()) {
                modelRepository.saveAll(modelsToInsert);
                log.info("Inserted {} new models for provider: {}",
                        modelsToInsert.size(), provider.getName());
            }

            if (!modelsToDelete.isEmpty()) {
                modelRepository.deleteAll(modelsToDelete);
                log.info("Deleted {} models for provider: {}",
                        modelsToDelete.size(), provider.getName());
            }

            int totalProcessed = modelsToUpdate.size() + modelsToInsert.size();

            log.info("Successfully synced selected models for provider: {} - total: {}, updated: {}, inserted: {}, deleted: {}",
                    provider.getName(), selectedModelIds.size(), modelsToUpdate.size(),
                    modelsToInsert.size(), modelsToDelete.size());

            return SyncModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .totalModels(selectedModelIds.size())
                .syncedModels(totalProcessed)
                .failedModels(0)
                .deletedModels(modelsToDelete.size())
                .syncedAt(LocalDateTime.now())
                .success(true)
                .build();

        } catch (Exception e) {
            log.error("Failed to sync selected models for provider: {}", provider.getName(), e);

            return SyncModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .totalModels(0)
                .syncedModels(0)
                .failedModels(0)
                .deletedModels(0)
                .syncedAt(LocalDateTime.now())
                .errorMessage(e.getMessage())
                .success(false)
                .build();
        }
    }

    /**
     * 从提供商API同步模型列表（增量同步）
     * - 保留现有模型的enabled状态
     * - 更新模型元数据
     * - 删除提供商已删除的模型
     * - 新增模型默认enabled=true
     */
    @Transactional
    public SyncModelsResponse syncModelsFromProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
            .orElseThrow(() -> new ProviderNotFoundException("Provider not found with id: " + providerId));

        log.info("Starting incremental model sync for provider: {}", provider.getName());

        try {
            // 1. 调用提供商API获取模型列表
            List<ProviderModel> providerModels = llmProviderService.fetchModels(provider);
            Set<String> newModelIds = providerModels.stream()
                .map(ProviderModel::getId)
                .collect(Collectors.toSet());

            // 2. 查询现有模型
            List<Model> existingModels = modelRepository.findByProviderId(providerId);
            Map<String, Model> existingModelMap = existingModels.stream()
                .collect(Collectors.toMap(Model::getModelId, Function.identity()));

            // 3. 准备批量操作列表
            List<Model> modelsToUpdate = new ArrayList<>();
            List<Model> modelsToInsert = new ArrayList<>();
            List<Model> modelsToDelete = new ArrayList<>();

            // 4. 对比处理：更新或插入
            for (ProviderModel pm : providerModels) {
                Model existing = existingModelMap.get(pm.getId());

                if (existing != null) {
                    // 模型已存在，更新元数据，保留enabled状态
                    existing.setDisplayName(pm.getDisplayName());
                    existing.setContextLength(pm.getContextLength());
                    existing.setDescription(pm.getDescription());
                    existing.setLastSyncedAt(LocalDateTime.now());
                    modelsToUpdate.add(existing);
                    log.debug("Updating existing model: {} (enabled={})", pm.getId(), existing.getEnabled());
                } else {
                    // 新模型，插入并启用
                    Model newModel = Model.builder()
                        .providerId(providerId)
                        .providerName(provider.getName())
                        .modelId(pm.getId())
                        .displayName(pm.getDisplayName())
                        .contextLength(pm.getContextLength())
                        .description(pm.getDescription())
                        .enabled(true)
                        .lastSyncedAt(LocalDateTime.now())
                        .build();
                    modelsToInsert.add(newModel);
                    log.debug("Inserting new model: {}", pm.getId());
                }
            }

            // 5. 找出需要删除的模型（提供商已删除的模型）
            modelsToDelete = existingModels.stream()
                .filter(m -> !newModelIds.contains(m.getModelId()))
                .collect(Collectors.toList());

            if (!modelsToDelete.isEmpty()) {
                log.info("Found {} models to delete for provider: {}", 
                        modelsToDelete.size(), provider.getName());
            }

            // 6. 执行批量操作
            if (!modelsToUpdate.isEmpty()) {
                modelRepository.saveAll(modelsToUpdate);
                log.info("Updated {} models for provider: {}", 
                        modelsToUpdate.size(), provider.getName());
            }

            if (!modelsToInsert.isEmpty()) {
                modelRepository.saveAll(modelsToInsert);
                log.info("Inserted {} new models for provider: {}", 
                        modelsToInsert.size(), provider.getName());
            }

            if (!modelsToDelete.isEmpty()) {
                modelRepository.deleteAll(modelsToDelete);
                log.info("Deleted {} models for provider: {}", 
                        modelsToDelete.size(), provider.getName());
            }

            int totalProcessed = modelsToUpdate.size() + modelsToInsert.size();

            log.info("Successfully synced models for provider: {} - total: {}, updated: {}, inserted: {}, deleted: {}",
                    provider.getName(), providerModels.size(), modelsToUpdate.size(), 
                    modelsToInsert.size(), modelsToDelete.size());

            return SyncModelsResponse.builder()
                .providerId(providerId)
                .providerName(provider.getName())
                .totalModels(providerModels.size())
                .syncedModels(totalProcessed)
                .failedModels(0)
                .deletedModels(modelsToDelete.size())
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
                .deletedModels(0)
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

    /**
     * 根据提供商ID和模型ID获取模型
     * 
     * @param providerId 提供商ID
     * @param modelId 模型ID（如: gpt-4, claude-3-opus-20240229）
     * @return 模型实体，如果不存在返回null
     */
    public Model getModelByProviderAndModelId(Long providerId, String modelId) {
        return modelRepository.findByProviderIdAndModelId(providerId, modelId)
            .orElse(null);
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
