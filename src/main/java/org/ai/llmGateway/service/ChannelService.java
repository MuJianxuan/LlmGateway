package org.ai.llmGateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.entity.*;
import org.ai.llmGateway.exception.ChannelNotFoundException;
import org.ai.llmGateway.repository.ChannelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 渠道服务
 * 管理LLM渠道配置（提供商+模型的组合）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final ProviderService providerService;
    private final HealthCheckService healthCheckService;

    /**
     * 创建渠道
     */
    @Transactional
    public ChannelResponse createChannel(CreateChannelRequest request) {
        log.info("Creating channel: {}", request.getName());

        // 验证提供商存在
        Provider provider = providerService.getProviderByNameId(request.getProviderId());
        if (provider == null) {
            throw new IllegalArgumentException("Provider not found with id: " + request.getProviderId());
        }

        // 检查模型别名是否唯一
        if (channelRepository.existsByModelAlias(request.getModelAlias())) {
            throw new IllegalArgumentException("Model alias '" + request.getModelAlias() + "' already exists");
        }

        // 验证权重
        if (request.getWeight() == null || request.getWeight() <= 0) {
            throw new IllegalArgumentException("Weight must be greater than 0");
        }

        Channel channel = new Channel();
        channel.setName(request.getName());
        channel.setProviderId(request.getProviderId());
        channel.setModelAlias(request.getModelAlias());
        channel.setModelName(request.getModelName());
        channel.setWeight(request.getWeight());
        channel.setTimeoutMs(request.getTimeoutMs() != null ? request.getTimeoutMs() : 30000);
        channel.setMaxRetries(request.getMaxRetries() != null ? request.getMaxRetries() : 3);
        channel.setRateLimitRpm(request.getRateLimitRpm() != null ? request.getRateLimitRpm() : 500);
        channel.setEnabled(true);
        channel.setHealthStatus("healthy");
        channel.setCreatedAt(LocalDateTime.now());
        channel.setUpdatedAt(LocalDateTime.now());

        channel = channelRepository.save(channel);

        // 异步执行健康检查
        healthCheckService.checkChannelHealth(channel.getId());

        log.info("Channel created successfully: id={}", channel.getId());

        return toResponse(channel, provider.getName());
    }

    /**
     * 获取所有渠道
     */
    public List<ChannelResponse> getAllChannels() {
        return channelRepository.findAll().stream()
                .map(channel -> {
                    Provider provider = providerService.getProviderByNameId(channel.getProviderId());
                    String providerName = provider != null ? provider.getName() : "Unknown";
                    return toResponse(channel, providerName);
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取启用的渠道
     */
    public List<ChannelResponse> getEnabledChannels() {
        return channelRepository.findByEnabledTrue().stream()
                .map(channel -> {
                    Provider provider = providerService.getProviderByNameId(channel.getProviderId());
                    String providerName = provider != null ? provider.getName() : "Unknown";
                    return toResponse(channel, providerName);
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取健康的渠道
     */
    public List<Channel> getHealthyEnabledChannels() {
        return channelRepository.findByEnabledTrueAndHealthStatus("healthy");
    }

    /**
     * 根据ID获取渠道
     */
    public ChannelResponse getChannelById(Long id) {
        Channel channel = channelRepository.findById(id)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found with id: " + id));

        Provider provider = providerService.getProviderByNameId(channel.getProviderId());
        String providerName = provider != null ? provider.getName() : "Unknown";

        return toResponse(channel, providerName);
    }

    /**
     * 根据模型别名获取渠道
     */
    public Channel getChannelByModelAlias(String modelAlias) {
        return channelRepository.findByModelAlias(modelAlias)
                .orElse(null);
    }

    /**
     * 根据模型别名获取活跃的渠道（启用且健康）
     * 
     * @param modelAlias 模型别名
     * @return 启用且健康的渠道
     * @throws ChannelNotFoundException 渠道不存在
     * @throws IllegalStateException 渠道已禁用或不健康
     */
    public Channel getActiveChannelByModelAlias(String modelAlias) {
        Channel channel = channelRepository.findByModelAlias(modelAlias)
                .orElseThrow(() -> new ChannelNotFoundException("Model not found: " + modelAlias));
        
        if (!channel.getEnabled()) {
            log.warn("Channel is disabled: modelAlias={}, channelId={}", modelAlias, channel.getId());
            throw new IllegalStateException("Channel '" + modelAlias + "' is disabled");
        }
        
        if (!"healthy".equals(channel.getHealthStatus())) {
            log.warn("Channel is unhealthy: modelAlias={}, channelId={}, status={}", 
                    modelAlias, channel.getId(), channel.getHealthStatus());
            throw new IllegalStateException("Channel '" + modelAlias + "' is unhealthy (status: " + channel.getHealthStatus() + ")");
        }
        
        return channel;
    }

    /**
     * 校验渠道关联的模型状态
     * 
     * @param channel 渠道实体
     * @param modelService 模型服务
     * @throws IllegalStateException 模型已禁用
     */
    public void validateChannelModelStatus(Channel channel, ModelService modelService) {
        // 根据providerId和modelName查询对应的Model
        org.ai.llmGateway.entity.Model model = modelService.getModelByProviderAndModelId(
            channel.getProviderId(), 
            channel.getModelName()
        );
        
        if (model != null && !model.getEnabled()) {
            log.warn("Model is disabled: providerId={}, modelId={}, channel={}", 
                    channel.getProviderId(), channel.getModelName(), channel.getModelAlias());
            throw new IllegalStateException("Model '" + channel.getModelName() + "' is disabled");
        }
        
        // 如果Model不存在（可能是手动创建的Channel），记录警告但不阻止请求
        if (model == null) {
            log.warn("Model not found in database: providerId={}, modelId={}, channel={}", 
                    channel.getProviderId(), channel.getModelName(), channel.getModelAlias());
        }
    }

    /**
     * 获取渠道实体
     */
    public Channel getChannelEntity(Long id) {
        return channelRepository.findById(id)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found with id: " + id));
    }

    /**
     * 更新渠道
     */
    @Transactional
    public ChannelResponse updateChannel(Long id, CreateChannelRequest request) {
        log.info("Updating channel: id={}", id);

        Channel channel = channelRepository.findById(id)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found with id: " + id));

        // 如果修改了模型别名，检查唯一性
        if (!channel.getModelAlias().equals(request.getModelAlias()) &&
            channelRepository.existsByModelAlias(request.getModelAlias())) {
            throw new IllegalArgumentException("Model alias '" + request.getModelAlias() + "' already exists");
        }

        channel.setName(request.getName());
        channel.setProviderId(request.getProviderId());
        channel.setModelAlias(request.getModelAlias());
        channel.setModelName(request.getModelName());
        channel.setWeight(request.getWeight() != null ? request.getWeight() : channel.getWeight());
        channel.setTimeoutMs(request.getTimeoutMs() != null ? request.getTimeoutMs() : channel.getTimeoutMs());
        channel.setMaxRetries(request.getMaxRetries() != null ? request.getMaxRetries() : channel.getMaxRetries());
        channel.setRateLimitRpm(request.getRateLimitRpm() != null ? request.getRateLimitRpm() : channel.getRateLimitRpm());
        channel.setUpdatedAt(LocalDateTime.now());

        channel = channelRepository.save(channel);

        // 重新执行健康检查
        healthCheckService.checkChannelHealth(channel.getId());

        Provider provider = providerService.getProviderByNameId(channel.getProviderId());
        String providerName = provider != null ? provider.getName() : "Unknown";

        log.info("Channel updated successfully: id={}", id);

        return toResponse(channel, providerName);
    }

    /**
     * 启用/禁用渠道
     */
    @Transactional
    public ChannelResponse toggleChannel(Long id) {
        Channel channel = channelRepository.findById(id)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found with id: " + id));

        // 自动反转当前状态
        boolean newEnabled = !channel.getEnabled();
        channel.setEnabled(newEnabled);
        channel.setUpdatedAt(LocalDateTime.now());

        channel = channelRepository.save(channel);

        log.info("Channel {}ed: id={}", newEnabled ? "enabl" : "disabl", id);

        Provider provider = providerService.getProviderByNameId(channel.getProviderId());
        String providerName = provider != null ? provider.getName() : "Unknown";

        return toResponse(channel, providerName);
    }

    /**
     * 删除渠道
     */
    @Transactional
    public void deleteChannel(Long id) {
        if (!channelRepository.existsById(id)) {
            throw new ChannelNotFoundException("Channel not found with id: " + id);
        }
        channelRepository.deleteById(id);
        log.info("Channel deleted: id={}", id);
    }

    /**
     * 获取可用渠道的总权重
     */
    public Integer getTotalWeights() {
        return channelRepository.sumWeightsByEnabledChannels();
    }

    /**
     * 转换为响应DTO
     */
    private ChannelResponse toResponse(Channel channel, String providerName) {
        return ChannelResponse.builder()
                .id(channel.getId())
                .name(channel.getName())
                .providerId(channel.getProviderId())
                .providerName(providerName)
                .modelAlias(channel.getModelAlias())
                .modelName(channel.getModelName())
                .weight(channel.getWeight())
                .timeoutMs(channel.getTimeoutMs())
                .maxRetries(channel.getMaxRetries())
                .rateLimitRpm(channel.getRateLimitRpm())
                .enabled(channel.getEnabled())
                .healthStatus(channel.getHealthStatus())
                .createdAt(channel.getCreatedAt())
                .updatedAt(channel.getUpdatedAt())
                .build();
    }
}
