package asia.lynne.aiassistantbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模型信息 DTO
 * 用于返回给前端的模型列表
 *
 * @author LingLed
 * @version 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelInfo {
    /**
     * 模型名称（用于选择模型）
     */
    private String name;

    /**
     * 模型显示名称（如：qwen-max、qwen-plus）
     */
    private String modelName;

    /**
     * 模型描述
     */
    private String description;

    /**
     * 温度参数
     */
    private Double temperature;

    /**
     * 最大 token 数
     */
    private Integer maxTokens;

    /**
     * 是否支持网络搜索
     */
    private Boolean supportsSearch;
}