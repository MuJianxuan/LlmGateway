package org.ai.llmGateway.controller;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.StatisticsSummary;
import org.ai.llmGateway.repository.RequestLogRepository;
import org.ai.llmGateway.repository.StatisticsRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 统计数据控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final RequestLogRepository requestLogRepository;
    private final StatisticsRepository statisticsRepository;

    @GetMapping("/summary")
    public ResponseEntity<StatisticsSummary> getSummary() {
        log.info("Getting statistics summary");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfToday = now.with(LocalTime.MIN);
        LocalDateTime startOfYesterday = startOfToday.minusDays(1);

        // 今日数据
        Long todayRequests = requestLogRepository.countByCreatedBetween(
            startOfToday, LocalDateTime.MAX
        );
        Long todaySuccess = requestLogRepository.countSuccessfulByCreatedBetween(
            startOfToday, LocalDateTime.MAX
        );

        // 昨日数据
        Long yesterdayRequests = requestLogRepository.countByCreatedBetween(
            startOfYesterday, startOfToday
        );
        Long yesterdaySuccess = requestLogRepository.countSuccessfulByCreatedBetween(
            startOfYesterday, startOfToday
        );

        double todaySuccessRate = todayRequests > 0 ? 
            (double) todaySuccess / todayRequests * 100 : 0;
        double yesterdaySuccessRate = yesterdayRequests > 0 ? 
            (double) yesterdaySuccess / yesterdayRequests * 100 : 0;

        // 计算环比变化
        Double requestChange = calculatePercentageChange(
            yesterdayRequests.doubleValue(), 
            todayRequests.doubleValue()
        );
        Double successRateChange = calculatePercentageChange(
            yesterdaySuccessRate, 
            todaySuccessRate
        );

        StatisticsSummary summary = StatisticsSummary.builder()
            .totalRequests(todayRequests)
            .yesterdayRequests(yesterdayRequests)
            .requestChangePercent(requestChange)
            .successRate(todaySuccessRate)
            .yesterdaySuccessRate(yesterdaySuccessRate)
            .successRateChangePercent(successRateChange)
            .p99Latency(0L)  // 需要实际计算
            .yesterdayP99Latency(0L)
            .latencyChangePercent(0.0)
            .estimatedCost(0.0)  // 需要实现成本计算
            .yesterdayCost(0.0)
            .costChangePercent(0.0)
            .build();

        return ResponseEntity.ok(summary);
    }

    private Double calculatePercentageChange(double oldValue, double newValue) {
        if (oldValue == 0) {
            return newValue > 0 ? 100.0 : 0.0;
        }
        return ((newValue - oldValue) / oldValue) * 100;
    }
}
