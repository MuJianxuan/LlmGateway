package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.RequestLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 请求日志Repository
 */
@Repository
public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {

    /**
     * 根据请求哈希查找
     */
    Optional<RequestLog> findByRequestHash(String requestHash);

    /**
     * 分页查询日志（支持筛选）
     */
    @Query("SELECT r FROM RequestLog r WHERE " +
           "(:startTime IS NULL OR r.createdAt >= :startTime) AND " +
           "(:endTime IS NULL OR r.createdAt <= :endTime) AND " +
           "(:statusCode IS NULL OR r.statusCode = :statusCode) AND " +
           "(:protocolType IS NULL OR r.protocolType = :protocolType) AND " +
           "(:channelId IS NULL OR r.channelId = :channelId) AND " +
           "(:apiKeyId IS NULL OR r.apiKeyId = :apiKeyId)")
    Page<RequestLog> findLogs(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("statusCode") Integer statusCode,
            @Param("protocolType") String protocolType,
            @Param("channelId") Long channelId,
            @Param("apiKeyId") Long apiKeyId,
            Pageable pageable
    );

    /**
     * 统计指定时间范围内的请求数
     */
    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.createdAt BETWEEN :startTime AND :endTime")
    Long countByCreatedBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 统计指定时间范围内的成功请求数
     */
    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.createdAt BETWEEN :startTime AND :endTime AND r.statusCode = 200")
    Long countSuccessfulByCreatedBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 根据API密钥和时间范围统计请求数
     */
    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.apiKeyId = :apiKeyId AND r.createdAt BETWEEN :startTime AND :endTime")
    Long countByApiKeyAndTime(@Param("apiKeyId") Long apiKeyId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 统计API密钥的Token消耗
     */
    @Query("SELECT COALESCE(SUM(r.tokenCount), 0) FROM RequestLog r WHERE r.apiKeyId = :apiKeyId AND r.createdAt BETWEEN :startTime AND :endTime")
    Long sumTokensByApiKeyAndTime(@Param("apiKeyId") Long apiKeyId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 删除30天前的日志
     */
    @Query("DELETE FROM RequestLog r WHERE r.createdAt < :date")
    void deleteOlderThan(@Param("date") LocalDateTime date);
}
