package org.ai.llmGateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.ApiKey;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.RequestLog;
import org.ai.llmGateway.entity.Statistics;
import org.ai.llmGateway.repository.*;
import org.ai.llmGateway.exception.RateLimitExceededException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 监控服务
 * 记录请求日志、聚合统计数据、实现速率限制
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorService {

    private final RequestLogRepository requestLogRepository;
    private final StatisticsRepository statisticsRepository;

    // 速率限制计数器 (apiKeyId -> 时间戳计数)
    private final ConcurrentHashMap<Long, RateLimitCounter> rateLimitCounters = new ConcurrentHashMap<>();

    /**
     * 记录请求日志（异步）
     */
    @Async
    @Transactional
    public void logRequest(RequestLog requestLog) {
        try {
            log.info("[ASYNC LOG] Saving request log: apiKeyId={}, channel={}, status={}, latency={}ms, isStreaming={}", 
                requestLog.getApiKeyId(), 
                requestLog.getChannelId(),
                requestLog.getStatusCode(),
                requestLog.getLatencyMs(),
                requestLog.getIsStreaming());
            
            RequestLog saved = requestLogRepository.save(requestLog);
            
            log.info("[ASYNC LOG] Request log SAVED SUCCESSFULLY: id={}, createdAt={}", 
                saved.getId(), saved.getCreatedAt());
                
        } catch (Exception e) {
            log.error("[ASYNC LOG] FAILED to save request log: apiKeyId={}, channel={}, status={}, error={}",
                requestLog.getApiKeyId(),
                requestLog.getChannelId(),
                requestLog.getStatusCode(),
                e.getMessage(), e);
            throw e; // 不再吞掉异常，抛出以便上层处理
        }
    }

    /**
     * 检查速率限制
     */
    public void checkRateLimit(ApiKey apiKey) throws RateLimitExceededException {
        RateLimitCounter counter = rateLimitCounters.computeIfAbsent(
            apiKey.getId(),
            k -> new RateLimitCounter()
        );

        long now = System.currentTimeMillis();
        long oneMinuteAgo = now - 60 * 1000;
        long oneDayAgo = now - 24 * 60 * 60 * 1000;

        synchronized (counter) {
            // 清理过期记录
            counter.timestamps.removeIf(timestamp -> timestamp < oneMinuteAgo);
            counter.dailyTimestamps.removeIf(timestamp -> timestamp < oneDayAgo);

            // 检查每分钟限制
            if (counter.timestamps.size() >= apiKey.getRateLimitRpm()) {
                long resetTime = counter.timestamps.get(0) + 60 * 1000;
                throw new RateLimitExceededException("Rate limit exceeded (RPM)", resetTime);
            }

            // 检查每天限制
            if (counter.getRateLimitRpd() > 0 && 
                counter.dailyTimestamps.size() >= apiKey.getRateLimitRpd()) {
                long resetTime = counter.dailyTimestamps.get(0) + 24 * 60 * 60 * 1000;
                throw new RateLimitExceededException("Rate limit exceeded (RPD)", resetTime);
            }

            // 增加计数
            counter.timestamps.add(now);
            counter.dailyTimestamps.add(now);
        }
    }

    /**
     * 聚合统计数据（每小时执行一次）
     */
//    @Scheduled(fixedRate = 60 * 60 * 1000)  // 每小时
    @Transactional
    public void aggregateStatistics() {
        log.info("Aggregating statistics");

        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(1);

        // 统计每个渠道的数据
        java.util.List<RequestLog> logs = requestLogRepository.findAll().stream()
                .filter(log -> log.getCreatedAt().isAfter(startTime) && 
                               log.getCreatedAt().isBefore(endTime) &&
                               log.getChannelId() != null)
                .toList();

        Map<Long, StatisticsAggregation> stats = new HashMap<>();

        for (RequestLog log : logs) {
            stats.computeIfAbsent(log.getChannelId(), k -> new StatisticsAggregation())
                    .add(log);
        }

        // 保存统计数据
        for (Map.Entry<Long, StatisticsAggregation> entry : stats.entrySet()) {
            StatisticsAggregation agg = entry.getValue();
            LocalDateTime metricHour = startTime.withMinute(0).withSecond(0).withNano(0);

            // 检查是否已存在
            Statistics existing = statisticsRepository
                    .findByChannelIdAndMetricHour(entry.getKey(), metricHour)
                    .orElse(null);

            if (existing != null) {
                existing.setRequestCount(existing.getRequestCount() + agg.totalRequests);
                existing.setSuccessCount(existing.getSuccessCount() + agg.successCount);
                existing.setErrorCount(existing.getErrorCount() + agg.errorCount);
                existing.setTotalTokens(existing.getTotalTokens() + agg.totalTokens);
                existing.setTotalLatencyMs(existing.getTotalLatencyMs() + agg.totalLatencyMs);
                statisticsRepository.save(existing);
            } else {
                Statistics newStats = new Statistics();
                newStats.setChannelId(entry.getKey());
                newStats.setMetricHour(metricHour);
                newStats.setRequestCount(agg.totalRequests);
                newStats.setSuccessCount(agg.successCount);
                newStats.setErrorCount(agg.errorCount);
                newStats.setTotalTokens(agg.totalTokens);
                newStats.setTotalLatencyMs(agg.totalLatencyMs);
                newStats.setCreatedAt(LocalDateTime.now());
                statisticsRepository.save(newStats);
            }
        }

        log.info("Statistics aggregation completed for {} channels", stats.size());
    }

    /**
     * 清理旧数据（每天执行一次）
     */
    @Scheduled(cron = "0 0 2 * * ?")  // 每天凌晨2点
    @Transactional
    public void cleanOldData() {
        log.info("Cleaning old data");

        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        // 删除30天前的请求日志
        long deletedLogs = requestLogRepository.countByCreatedBetween(
            LocalDateTime.MIN, thirtyDaysAgo
        );
        requestLogRepository.deleteOlderThan(thirtyDaysAgo);

        // 删除30天前的统计数据
        statisticsRepository.deleteOlderThan(thirtyDaysAgo);

        log.info("Cleaned {} old log records", deletedLogs);
    }

    /**
     * 统计聚合数据类
     */
    private static class StatisticsAggregation {
        int totalRequests = 0;
        int successCount = 0;
        int errorCount = 0;
        long totalTokens = 0;
        long totalLatencyMs = 0;

        void add(RequestLog log) {
            totalRequests++;
            if (log.getStatusCode() == 200) {
                successCount++;
            } else {
                errorCount++;
            }
            if (log.getTokenCount() != null) {
                totalTokens += log.getTokenCount();
            }
            totalLatencyMs += log.getLatencyMs();
        }
    }

    /**
     * 速率限制计数器类
     */
    private static class RateLimitCounter {
        private final java.util.List<Long> timestamps = new java.util.ArrayList<>();
        private final java.util.List<Long> dailyTimestamps = new java.util.ArrayList<>();

        public int getRateLimitRpd() {
            return 0;  // 从ApiKey获取，这里简化
        }
    }
}
