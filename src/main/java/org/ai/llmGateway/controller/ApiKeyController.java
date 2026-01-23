package org.ai.llmGateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.service.ApiKeyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * API密钥管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @GetMapping
    public ResponseEntity<List<ApiKeyResponse>> getAllApiKeys() {
        log.info("Getting all API keys");
        List<ApiKeyResponse> keys = apiKeyService.getAllApiKeys();
        return ResponseEntity.ok(keys);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiKeyResponse> getApiKey(@PathVariable Long id) {
        log.info("Getting API key: id={}", id);
        ApiKeyResponse key = apiKeyService.getApiKeyWithStats(id);
        return ResponseEntity.ok(key);
    }

    @PostMapping
    public ResponseEntity<ApiKeyResponse> createApiKey(@Valid @RequestBody CreateApiKeyRequest request) {
        log.info("Creating API key: {}", request.getName());
        ApiKeyResponse key = apiKeyService.createApiKey(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(key);
    }

    /**
     * 更新API密钥（新增）
     */
    @PatchMapping("/{id}")
    public ResponseEntity<ApiKeyResponse> updateApiKey(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApiKeyRequest request) {
        log.info("Updating API key: id={}", id);
        ApiKeyResponse key = apiKeyService.updateApiKey(id, request);
        return ResponseEntity.ok(key);
    }

    /**
     * 查看完整密钥（新增）
     */
    @GetMapping("/{id}/reveal")
    public ResponseEntity<RevealApiKeyResponse> revealApiKey(@PathVariable Long id) {
        log.info("Revealing API key: id={}", id);
        RevealApiKeyResponse key = apiKeyService.revealApiKey(id);
        return ResponseEntity.ok(key);
    }

    /**
     * 重新生成密钥（新增，可选）
     */
    @PostMapping("/{id}/regenerate")
    public ResponseEntity<ApiKeyResponse> regenerateApiKey(@PathVariable Long id) {
        log.info("Regenerating API key: id={}", id);
        ApiKeyResponse key = apiKeyService.regenerateApiKey(id);
        return ResponseEntity.ok(key);
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ApiKeyResponse> toggleApiKey(
            @PathVariable Long id,
            @RequestParam(required = false) Boolean enabled) {
        log.info("Toggling API key: id={}, enabled={}", id, enabled);
        ApiKeyResponse key = apiKeyService.toggleApiKey(id, enabled != null ? enabled : null);
        return ResponseEntity.ok(key);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApiKey(@PathVariable Long id) {
        log.info("Deleting API key: id={}", id);
        apiKeyService.deleteApiKey(id);
        return ResponseEntity.noContent().build();
    }
}
