package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.Model;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 模型Repository
 */
@Repository
public interface ModelRepository extends JpaRepository<Model, Long> {

    /**
     * 查找指定提供商的启用模型
     */
    List<Model> findByProviderIdAndEnabledTrue(Long providerId);

    /**
     * 查找指定提供商的所有模型
     */
    List<Model> findByProviderId(Long providerId);

    /**
     * 删除指定提供商的所有模型
     */
    @Modifying
    @Query("DELETE FROM Model m WHERE m.providerId = :providerId")
    void deleteByProviderId(@Param("providerId") Long providerId);

    /**
     * 检查模型是否已存在
     */
    boolean existsByProviderIdAndModelId(Long providerId, String modelId);

    /**
     * 查找指定提供商和模型ID的记录
     */
    Optional<Model> findByProviderIdAndModelId(Long providerId, String modelId);
}
