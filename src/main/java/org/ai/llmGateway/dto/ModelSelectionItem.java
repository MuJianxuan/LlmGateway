package org.ai.llmGateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 模型选择项DTO（用于同步选择弹窗）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModelSelectionItem {
    /**
     * 模型ID（如: gpt-4o, claude-3-5-sonnet-20241022）
     */
    private String modelId;

    /**
     * 显示名称（如: GPT-4o, Claude 3.5 Sonnet）
     */
    private String displayName;

    /**
     * 上下文长度（token数量）
     */
    private Integer contextLength;

    /**
     * 是否已同步到数据库
     */
    private Boolean synced;

    /**
     * 启用状态（仅synced=true时有值）
     */
    private Boolean enabled;

    /**
     * 最后同步时间
     */
    private LocalDateTime lastSyncedAt;
}
