package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统计摘要DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsSummary {

    private Long totalRequests;
    private Long yesterdayRequests;
    private Double requestChangePercent;  // 环比变化百分比

    private Double successRate;
    private Double yesterdaySuccessRate;
    private Double successRateChangePercent;

    private Long p99Latency;
    private Long yesterdayP99Latency;
    private Double latencyChangePercent;

    private Double estimatedCost;
    private Double yesterdayCost;
    private Double costChangePercent;
}
