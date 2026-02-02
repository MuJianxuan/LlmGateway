package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.LoginLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录日志Repository
 */
@Repository
public interface LoginLogRepository extends JpaRepository<LoginLog, Long> {

    /**
     * 查询用户最近的登录日志
     */
    @Query("SELECT l FROM LoginLog l WHERE l.username = :username ORDER BY l.loginTime DESC")
    List<LoginLog> findByUsernameOrderByLoginTimeDesc(@Param("username") String username);

    /**
     * 查询指定时间范围内的登录日志
     */
    List<LoginLog> findByLoginTimeBetweenOrderByLoginTimeDesc(
            LocalDateTime startTime,
            LocalDateTime endTime
    );

    /**
     * 查询最近的登录日志（限制数量）
     */
    @Query(value = "SELECT * FROM login_logs ORDER BY login_time DESC LIMIT :limit", nativeQuery = true)
    List<LoginLog> findRecentLogs(@Param("limit") int limit);
}
