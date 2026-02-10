package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.Statistics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 统计数据Repository
 */
@Repository
public interface StatisticsRepository extends JpaRepository<Statistics, Long> {

    /**
     * 根据渠道ID和统计小时查找
     */
    Optional<Statistics> findByChannelIdAndMetricHour(Long channelId, LocalDateTime metricHour);

    /**
     * 统计指定渠道的总请求数
     */
    @Query("SELECT COALESCE(SUM(s.requestCount), 0) FROM Statistics s WHERE s.channelId = :channelId")
    Integer sumRequestCountByChannel(@Param("channelId") Long channelId);

    /**
     * 统计指定渠道的总成功数
     */
    @Query("SELECT COALESCE(SUM(s.successCount), 0) FROM Statistics s WHERE s.channelId = :channelId")
    Integer sumSuccessCountByChannel(@Param("channelId") Long channelId);

    /**
     * 统计指定渠道的总Token数
     */
    @Query("SELECT COALESCE(SUM(s.totalTokens), 0) FROM Statistics s WHERE s.channelId = :channelId")
    Long sumTotalTokensByChannel(@Param("channelId") Long channelId);

    /**
     * 统计指定时间范围内的总延迟
     */
    @Query("SELECT COALESCE(SUM(s.totalLatencyMs), 0) FROM Statistics s WHERE s.channelId = :channelId AND s.metricHour BETWEEN :startTime AND :endTime")
    Long sumTotalLatency(@Param("channelId") Long channelId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 删除旧统计数据（保留30天）
     */
    @Query("DELETE FROM Statistics s WHERE s.metricHour < :date")
    void deleteOlderThan(@Param("date") LocalDateTime date);
}
