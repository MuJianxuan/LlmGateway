package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * API密钥Repository
 */
@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    /**
     * 根据密钥哈希查找
     */
    Optional<ApiKey> findByKeyHash(String keyHash);

    /**
     * 查找所有启用的密钥
     */
    List<ApiKey> findByEnabledTrue();

    /**
     * 判断密钥哈希是否存在
     */
    boolean existsByKeyHash(String keyHash);

    /**
     * 根据名称模糊查询
     */
    List<ApiKey> findByNameContainingIgnoreCase(String name);
}
