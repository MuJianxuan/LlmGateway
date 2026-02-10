package org.ai.llmGateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.ChannelResponse;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.service.ChannelService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 模型列表控制器
 * 提供OpenAI标准的 /v1/models 端点
 */
@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ModelsController {

    private final ChannelService channelService;

    /**
     * GET /v1/models - 返回可用模型列表
     * OpenAI标准格式
     */
    @GetMapping("/models")
    public ResponseEntity<ModelListResponse> getModels() {
        log.info("Getting available models");

        List<Channel> channels = channelService.getHealthyEnabledChannels();

        // 转换为模型列表（去重）
        List<ModelData> models = channels.stream()
                .distinct()
                .map(channel -> ModelData.builder()
                        .id(channel.getModelAlias())
                        .object("model")
                        .created(System.currentTimeMillis() / 1000)
                        .ownedBy(getProviderName(channel))
                        .build())
                .collect(Collectors.toList());

        ModelListResponse response = ModelListResponse.builder()
                .object("list")
                .data(models)
                .build();

        return ResponseEntity.ok(response);
    }

    private String getProviderName(Channel channel) {
        // 简化：根据providerId获取名称
        // 实际实现需要调用ProviderService
        return "provider-" + channel.getProviderId();
    }

    /**
     * 模型列表响应（OpenAI格式）
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ModelListResponse {
        private String object;
        private List<ModelData> data;
    }

    /**
     * 模型数据（OpenAI格式）
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ModelData {
        private String id;
        private String object;
        private Long created;
        private String ownedBy;
    }
}
