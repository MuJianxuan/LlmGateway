package org.ai.llmGateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.TestConnectionResponse;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.repository.ChannelRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 健康检查服务
 * 定期检查渠道的健康状态
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HealthCheckService {

    private final ChannelRepository channelRepository;
    private final ProviderService providerService;

    // 健康检查间隔（秒）
    private static final int HEALTH_CHECK_INTERVAL = 30;

    // 失败阈值
    private static final int FAILURE_THRESHOLD = 3;

    // 健康状态缓存（可使用Redis或Caffeine）
    // 简化版：使用内存缓存

    /**
     * 检查单个渠道的健康状态（异步）
     */
    public CompletableFuture<Void> checkChannelHealth(Long channelId) {
        return CompletableFuture.runAsync(() -> {
            try {
                Channel channel = channelRepository.findById(channelId).orElse(null);
                if (channel == null || !channel.getEnabled()) {
                    return;
                }

                log.debug("Checking health for channel: id={}, name={}", channelId, channel.getName());

            TestConnectionResponse result = providerService.testConnection(channel.getProviderId());

                if (result.getSuccess()) {
                    // 健康检查成功
                    if (!"healthy".equals(channel.getHealthStatus())) {
                        log.info("Channel is now healthy: id={}", channelId);
                        channel.setHealthStatus("healthy");
                        channelRepository.save(channel);
                    }
                } else {
                    // 健康检查失败
                    log.warn("Channel health check failed: id={}, error={}", channelId, result.getError());
                    
                    // 可以增加失败计数逻辑
                    // 简化版：立即标记为不健康
                    if ("healthy".equals(channel.getHealthStatus())) {
                        log.warn("Marking channel as unhealthy: id={}", channelId);
                        channel.setHealthStatus("unhealthy");
                        channelRepository.save(channel);
                    }
                }
            } catch (Exception e) {
                log.error("Error during health check for channel: id={}", channelId, e);
            }
        });
    }

    /**
     * 定时健康检查所有启用的渠道
     * 每30秒执行一次
     */
//    @Scheduled(fixedDelay = HEALTH_CHECK_INTERVAL * 1000)
    public void scheduledHealthCheck() {
        log.debug("Starting scheduled health check for all enabled channels");

        List<Channel> channels = channelRepository.findByEnabledTrue();

        CompletableFuture.allOf(
            channels.stream()
                .map(channel -> checkChannelHealth(channel.getId()))
                .toArray(CompletableFuture[]::new)
        ).thenRun(() -> {
            log.debug("Scheduled health check completed for {} channels", channels.size());
        }).exceptionally(ex -> {
            log.error("Error during scheduled health check", ex);
            return null;
        });
    }

    /**
     * 尝试恢复不健康的渠道
     * 每5分钟尝试一次
     */
//    @Scheduled(fixedDelay = 5 * 60 * 1000)
    public void attemptUnhealthyRecovery() {
        log.debug("Attempting recovery for unhealthy channels");

        List<Channel> unhealthyChannels = channelRepository.findAll().stream()
                .filter(c -> c.getEnabled() && "unhealthy".equals(c.getHealthStatus()))
                .toList();

        if (!unhealthyChannels.isEmpty()) {
            log.info("Attempting recovery for {} unhealthy channels", unhealthyChannels.size());
            
            CompletableFuture.allOf(
                unhealthyChannels.stream()
                    .map(channel -> checkChannelHealth(channel.getId()))
                    .toArray(CompletableFuture[]::new)
            ).thenRun(() -> {
                log.debug("Recovery attempt completed");
            });
        }
    }

    /**
     * 获取渠道的健康状态（带缓存）
     */
    @Cacheable(value = "channelHealth", key = "#channelId")
    public String getChannelHealthStatus(Long channelId) {
        Channel channel = channelRepository.findById(channelId).orElse(null);
        return channel != null ? channel.getHealthStatus() : "unknown";
    }

    /**
     * 清除渠道健康状态缓存
     */
    @CacheEvict(value = "channelHealth", key = "#channelId")
    public void evictChannelHealthCache(Long channelId) {
        log.debug("Evicted health cache for channel: id={}", channelId);
    }
}
