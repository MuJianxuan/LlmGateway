package org.ai.llmGateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.service.ModelService;
import org.ai.llmGateway.service.ProviderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 提供商管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/providers")
@RequiredArgsConstructor
public class ProviderController {

    private final ProviderService providerService;
    private final ModelService modelService;

    @GetMapping
    public ResponseEntity<List<ProviderResponse>> getAllProviders() {
        log.info("Getting all providers");
        List<ProviderResponse> providers = providerService.getAllProviders();
        return ResponseEntity.ok(providers);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProviderResponse> getProvider(@PathVariable Long id) {
        log.info("Getting provider: id={}", id);
        ProviderResponse provider = providerService.getProviderById(id);
        return ResponseEntity.ok(provider);
    }

    @PostMapping
    public ResponseEntity<ProviderResponse> createProvider(@Valid @RequestBody CreateProviderRequest request) {
        log.info("Creating provider: {}", request.getName());
        ProviderResponse provider = providerService.createProvider(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(provider);
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<TestConnectionResponse> testConnection(@PathVariable Long id) {
        log.info("Testing connection for provider: id={}", id);
        TestConnectionResponse result = providerService.testConnection(id);
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProvider(@PathVariable Long id) {
        log.info("Deleting provider: id={}", id);
        providerService.deleteProvider(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ProviderResponse> toggleProvider(
            @PathVariable Long id,
            @RequestParam Boolean enabled) {
        log.info("Toggling provider status: id={}, enabled={}", id, enabled);
        ProviderResponse provider = providerService.updateProviderStatus(id, enabled);
        return ResponseEntity.ok(provider);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProviderResponse> updateProvider(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProviderRequest request) {
        log.info("Updating provider: id={}", id);
        ProviderResponse provider = providerService.updateProvider(id, request);
        return ResponseEntity.ok(provider);
    }

    /**
     * 获取提供商的可用模型列表（含同步状态）
     * GET /admin/api/providers/{id}/models
     */
    @GetMapping("/{id}/models")
    public ResponseEntity<ProviderModelsResponse> getProviderModels(@PathVariable Long id) {
        log.info("Getting available models for provider: id={}", id);
        ProviderModelsResponse response = modelService.getProviderModels(id);
        return ResponseEntity.ok(response);
    }

    /**
     * 选择性同步模型
     * POST /admin/api/providers/{id}/sync-models
     */
    @PostMapping("/{id}/sync-models")
    public ResponseEntity<SyncModelsResponse> syncSelectedModels(
            @PathVariable Long id,
            @Valid @RequestBody SyncSelectedModelsRequest request) {
        log.info("Syncing selected models for provider: id={}, count={}", id, request.getSelectedModelIds().size());
        SyncModelsResponse response = modelService.syncSelectedModels(id, request.getSelectedModelIds());
        return ResponseEntity.ok(response);
    }
}
