package org.ai.llmGateway.repository;

import org.ai.llmGateway.entity.Provider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 提供商Repository
 */
@Repository
public interface ProviderRepository extends JpaRepository<Provider, Long> {

    /**
     * 根据名称查找提供商
     */
    Optional<Provider> findByName(String name);

    /**
     * 根据名称查找提供商
     */
    Provider findByNameIgnoreCase(String name);

    /**
     * 查找所有启用的提供商
     */
    List<Provider> findByEnabledTrue();
}
