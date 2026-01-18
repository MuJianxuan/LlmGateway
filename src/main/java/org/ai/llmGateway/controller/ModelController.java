package org.ai.llmGateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.BatchSyncResponse;
import org.ai.llmGateway.dto.ModelResponse;
import org.ai.llmGateway.dto.SyncModelsResponse;
import org.ai.llmGateway.service.ModelService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 模型管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/models")
@RequiredArgsConstructor
public class ModelController {

    private final ModelService modelService;

    /**
     * 同步指定提供商的模型列表
     * POST /admin/api/models/sync/{providerId}
     */
    @PostMapping("/sync/{providerId}")
    public ResponseEntity<SyncModelsResponse> syncModels(
            @PathVariable Long providerId) {
        log.info("Syncing models for provider: {}", providerId);
        SyncModelsResponse response = modelService.syncModelsFromProvider(providerId);
        return ResponseEntity.ok(response);
    }

    /**
     * 批量同步所有提供商
     * POST /admin/api/models/sync/all
     */
    @PostMapping("/sync/all")
    public ResponseEntity<BatchSyncResponse> syncAllModels() {
        log.info("Syncing all providers");
        BatchSyncResponse response = modelService.syncAllProviders();
        return ResponseEntity.ok(response);
    }

    /**
     * 获取指定提供商的模型列表
     * GET /admin/api/models/provider/{providerId}
     */
    @GetMapping("/provider/{providerId}")
    public ResponseEntity<List<ModelResponse>> getModelsByProvider(
            @PathVariable Long providerId) {
        log.info("Getting models for provider: {}", providerId);
        List<ModelResponse> models = modelService.getModelsByProvider(providerId);
        return ResponseEntity.ok(models);
    }

    /**
     * 获取所有模型（供渠道创建时选择）
     * GET /admin/api/models
     */
    @GetMapping
    public ResponseEntity<List<ModelResponse>> getAllModels() {
        log.info("Getting all models");
        List<ModelResponse> models = modelService.getAllModels();
        return ResponseEntity.ok(models);
    }

    /**
     * 启用/禁用模型
     * PUT /admin/api/models/{id}/toggle
     */
    @PutMapping("/{id}/toggle")
    public ResponseEntity<Void> toggleModel(@PathVariable Long id) {
        log.info("Toggling model: {}", id);
        modelService.toggleModel(id);
        return ResponseEntity.ok().build();
    }
}
