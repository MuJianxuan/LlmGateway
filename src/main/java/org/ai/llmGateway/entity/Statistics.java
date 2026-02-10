package org.ai.llmGateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 统计数据实体
 * 按小时聚合统计数据（仪表盘展示）
 */
@Entity
@Table(name = "statistics",
    indexes = @Index(name = "idx_channel_hour", columnList = "channel_id, metric_hour"))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Statistics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 关联的渠道ID
     */
    @Column(name = "channel_id", nullable = false)
    private Long channelId;

    /**
     * 统计小时（整点）
     */
    @Column(name = "metric_hour", nullable = false)
    private LocalDateTime metricHour;

    /**
     * 请求总数
     */
    @Column(name = "request_count", nullable = false)
    private Integer requestCount = 0;

    /**
     * 成功数
     */
    @Column(name = "success_count", nullable = false)
    private Integer successCount = 0;

    /**
     * 失败数
     */
    @Column(name = "error_count", nullable = false)
    private Integer errorCount = 0;

    /**
     * Token总消耗
     */
    @Column(name = "total_tokens", nullable = false)
    private Long totalTokens = 0L;

    /**
     * 延迟总和（用于计算平均值）
     */
    @Column(name = "total_latency_ms", nullable = false)
    private Long totalLatencyMs = 0L;

    /**
     * 创建时间
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
