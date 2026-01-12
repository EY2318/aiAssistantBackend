package asia.lynne.aiassistantbackend.aiService.factory;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import asia.lynne.aiassistantbackend.config.ModelConfigProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态模型工厂
 * 根据配置自动创建多个模型实例
 * 每个模型配置会创建 enableSearch=true 和 enableSearch=false 两个实例
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicModelFactory {

    private final ModelConfigProperties modelConfigProperties;

    /**
     * 存储所有流式模型
     * key: 模型名称 + "_" + 搜索状态
     * value: StreamingChatModel 实例
     */
    private final Map<String, StreamingChatModel> streamingModels = new HashMap<>();

    /**
     * 存储所有非流式模型
     * key: 模型名称 + "_" + 搜索状态
     * value: ChatModel 实例
     */
    private final Map<String, ChatModel> chatModels = new HashMap<>();

    /**
     * 初始化所有模型
     */
    public void initializeModels() {
        List<ModelConfigProperties.Model> modelConfigs = modelConfigProperties.getModels();

        if (modelConfigs == null || modelConfigs.isEmpty()) {
            log.warn("未配置任何模型，请检查 application.yml 中的 ai.models 配置");
            return;
        }

        log.info("开始初始化模型，共 {} 个有效配置", modelConfigs.size());

        for (ModelConfigProperties.Model config : modelConfigs) {
            // 创建 enableSearch=true 的模型
            createModel(config, true);

            // 创建 enableSearch=false 的模型
            createModel(config, false);
        }

        log.info("模型初始化完成，流式模型数量: {}, 非流式模型数量: {}",
                streamingModels.size(), chatModels.size());
    }

    /**
     * 创建模型实例
     *
     * @param config 模型配置
     * @param enableSearch 是否启用搜索
     */
    private void createModel(ModelConfigProperties.Model config, boolean enableSearch) {
        String modelKey = config.getName() + "_" + (enableSearch ? "withSearch" : "withoutSearch");

        try {
            // 创建流式模型
            QwenStreamingChatModel.QwenStreamingChatModelBuilder streamingBuilder = QwenStreamingChatModel.builder()
                    .apiKey(config.getApiKey())
                    .modelName(config.getModelName())
                    .enableSearch(enableSearch)
                    .temperature(config.getTemperature().floatValue())
                    .maxTokens(config.getMaxTokens());

            // 设置停止词
            if (config.getStops() != null && !config.getStops().isEmpty()) {
                streamingBuilder.stops(config.getStops());
            }

            // 设置 Top P
            if (config.getTopP() != null) {
                streamingBuilder.topP(config.getTopP());
            }

            // 设置 Top K
            if (config.getTopK() != null) {
                streamingBuilder.topK(config.getTopK());
            }

            StreamingChatModel streamingModel = streamingBuilder.build();
            streamingModels.put(modelKey, streamingModel);

            // 创建非流式模型
            QwenChatModel chatModel = QwenChatModel.builder()
                    .apiKey(config.getApiKey())
                    .modelName(config.getModelName())
                    .enableSearch(enableSearch)
                    .temperature(config.getTemperature().floatValue())
                    .maxTokens(config.getMaxTokens())
                    .build();

            chatModels.put(modelKey, chatModel);

            log.info("成功创建模型: {} (enableSearch: {}, modelName: {})",
                    config.getName(), enableSearch, config.getModelName());

        } catch (Exception e) {
            log.error("创建模型失败: {} (enableSearch: {})", config.getName(), enableSearch, e);
        }
    }

    /**
     * 获取流式模型
     *
     * @param modelName 模型名称
     * @param enableSearch 是否启用搜索
     * @return StreamingChatModel 实例，如果不存在则返回 null
     */
    public StreamingChatModel getStreamingModel(String modelName, boolean enableSearch) {
        String modelKey = modelName + "_" + (enableSearch ? "withSearch" : "withoutSearch");
        return streamingModels.get(modelKey);
    }

    /**
     * 获取非流式模型
     *
     * @param modelName 模型名称
     * @param enableSearch 是否启用搜索
     * @return ChatModel 实例，如果不存在则返回 null
     */
    public ChatModel getChatModel(String modelName, boolean enableSearch) {
        String modelKey = modelName + "_" + (enableSearch ? "withSearch" : "withoutSearch");
        return chatModels.get(modelKey);
    }

    /**
     * 获取所有流式模型
     *
     * @return 流式模型映射
     */
    public Map<String, StreamingChatModel> getAllStreamingModels() {
        return new HashMap<>(streamingModels);
    }

    /**
     * 获取所有非流式模型
     *
     * @return 非流式模型映射
     */
    public Map<String, ChatModel> getAllChatModels() {
        return new HashMap<>(chatModels);
    }
}