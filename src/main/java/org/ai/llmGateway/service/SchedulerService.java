package org.ai.llmGateway.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.repository.ChannelRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 调度器服务
 * 使用加权轮询算法调度请求到不同的渠道
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulerService {

    private final ChannelRepository channelRepository;
    private final ChannelService channelService;

    // 用于平滑加权轮询
    private final List<ChannelHealthWeight> channelWeights = new ArrayList<>();
    private final AtomicInteger currentIndex = new AtomicInteger(0);

    /**
     * 选择一个渠道（加权轮询）
     */
    public Channel selectChannel(String modelAlias) {
        List<Channel> healthyChannels = channelService.getHealthyEnabledChannels();
        
        // 过滤匹配模型别名的渠道
        List<Channel> availableChannels = healthyChannels.stream()
                .filter(c -> c.getModelAlias().equals(modelAlias))
                .toList();

        if (availableChannels.isEmpty()) {
            log.warn("No healthy channels found for model alias: {}", modelAlias);
            return null;
        }

        if (availableChannels.size() == 1) {
            return availableChannels.get(0);
        }

        // 使用加权轮询算法
        return weightedRoundRobin(availableChannels);
    }

    /**
     * 加权轮询算法
     * 简化版：根据权重比例随机选择
     */
    private Channel weightedRoundRobin(List<Channel> channels) {
        // 计算总权重
        int totalWeight = channels.stream()
                .mapToInt(Channel::getWeight)
                .sum();

        // 生成随机数
        int random = new Random().nextInt(totalWeight);
        
        // 根据权重选择
        int currentWeight = 0;
        for (Channel channel : channels) {
            currentWeight += channel.getWeight();
            if (random < currentWeight) {
                log.debug("Selected channel: id={}, name={}, weight={}", 
                    channel.getId(), channel.getName(), channel.getWeight());
                return channel;
            }
        }

        // 默认返回第一个
        return channels.get(0);
    }

    /**
     * 更新渠道权重缓存
     */
    public void updateChannelWeights() {
        log.debug("Updating channel weights cache");
        
        List<Channel> allChannels = channelRepository.findByEnabledTrue();
        channelWeights.clear();
        
        for (Channel channel : allChannels) {
            channelWeights.add(new ChannelHealthWeight(
                channel.getId(),
                channel.getWeight(),
                "healthy".equals(channel.getHealthStatus())
            ));
        }
        
        currentIndex.set(0);
    }

    /**
     * 获取渠道统计信息
     */
    public List<Channel> getChannelStatistics() {
        List<Channel> channels = channelService.getAllChannels().stream()
                .map(resp -> {
                    try {
                        return channelService.getChannelEntity(resp.getId());
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(c -> c != null)
                .toList();
        
        return channels;
    }

    private static class ChannelHealthWeight {
        private Long channelId;
        private Integer weight;
        private Boolean healthy;

        public ChannelHealthWeight(Long channelId, Integer weight, Boolean healthy) {
            this.channelId = channelId;
            this.weight = weight;
            this.healthy = healthy;
        }

        public Long getChannelId() {
            return channelId;
        }

        public Integer getWeight() {
            return weight;
        }

        public Boolean getHealthy() {
            return healthy;
        }
    }
}
