package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 渠道Repository
 */
@Repository
public interface ChannelRepository extends JpaRepository<Channel, Long> {

    /**
     * 根据模型别名查找渠道
     */
    Optional<Channel> findByModelAlias(String modelAlias);

    /**
     * 查找所有启用的渠道
     */
    List<Channel> findByEnabledTrue();

    /**
     * 查找所有启用的健康渠道
     */
    List<Channel> findByEnabledTrueAndHealthStatus(String healthStatus);

    /**
     * 根据提供商ID查找渠道
     */
    List<Channel> findByProviderId(Long providerId);

    /**
     * 查询启用渠道的总权重
     */
    @Query("SELECT COALESCE(SUM(c.weight), 0) FROM Channel c WHERE c.enabled = true AND c.healthStatus = 'healthy'")
    Integer sumWeightsByEnabledChannels();

    /**
     * 判断模型别名是否存在
     */
    boolean existsByModelAlias(String modelAlias);

    /**
     * 根据提供商ID和模型名查找
     */
    Optional<Channel> findByProviderIdAndModelName(Long providerId, String modelName);
}
