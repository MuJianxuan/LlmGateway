package org.ai.llmGateway.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 选择性同步模型请求DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SyncSelectedModelsRequest {
    /**
     * 选中的模型ID列表
     */
    @NotEmpty(message = "Selected model IDs cannot be empty")
    private List<String> selectedModelIds;
}
