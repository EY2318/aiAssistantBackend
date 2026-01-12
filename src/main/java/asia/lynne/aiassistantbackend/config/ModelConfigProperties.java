package asia.lynne.aiassistantbackend.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 模型配置属性
 * 从 application.yml 中读取模型配置
 * 支持配置多个模型，每个模型会自动创建 enableSearch=true 和 enableSearch=false 两个实例
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class ModelConfigProperties {

    /**
     * 模型配置列表
     */
    private List<Model> models;

    /**
     * 配置加载后自动过滤无效的模型配置
     */
    @PostConstruct
    public void init() {
        if (models == null || models.isEmpty()) {
            log.warn("未配置任何模型，请检查 application.yml 中的 ai.models 配置");
            return;
        }

        int originalSize = models.size();
        
        // 过滤无效配置
        models = models.stream()
                .filter(this::isValidModel)
                .collect(Collectors.toList());

        int filteredCount = originalSize - models.size();
        
        if (filteredCount > 0) {
            log.info("已过滤 {} 个无效的模型配置，剩余 {} 个有效配置", filteredCount, models.size());
        } else {
            log.info("所有 {} 个模型配置均有效", models.size());
        }
    }

    /**
     * 验证模型配置是否有效
     *
     * @param model 模型配置
     * @return 是否有效
     */
    private boolean isValidModel(Model model) {
        // 检查是否启用
        if (model.getEnabled() == null || !model.getEnabled()) {
            log.info("模型 {} 已禁用，将被过滤", model.getName());
            return false;
        }

        // 验证必填字段
        if (model.getApiKey() == null || model.getApiKey().trim().isEmpty()) {
            log.warn("模型 {} 缺少 API Key，将被过滤", model.getName());
            return false;
        }

        if (model.getModelName() == null || model.getModelName().trim().isEmpty()) {
            log.warn("模型 {} 缺少 modelName，将被过滤", model.getName());
            return false;
        }

        return true;
    }

    /**
     * 单个模型配置
     */
    @Data
    public static class Model {
        /**
         * 模型名称（用于识别和选择模型）
         */
        private String name;

        /**
         * 通义千问 API Key（必填）
         */
        private String apiKey;

        /**
         * 模型名称（必填），如：qwen-max、qwen-plus、qwen-turbo
         */
        private String modelName;

        /**
         * 温度参数，控制输出的随机性
         * 默认值：0.7
         */
        private Double temperature = 0.7;

        /**
         * 最大输出 token 数
         * 默认值：4096
         */
        private Integer maxTokens = 4096;

        /**
         * 停止词列表
         * 默认值：空列表
         */
        private List<String> stops;

        /**
         * Top P 采样参数
         * 默认值：null（使用模型默认值）
         */
        private Double topP;

        /**
         * Top K 采样参数
         * 默认值：null（使用模型默认值）
         */
        private Integer topK;

        /**
         * 是否启用该模型
         * 默认值：true
         */
        private Boolean enabled = true;

        /**
         * 模型描述
         */
        private String description;
    }
}