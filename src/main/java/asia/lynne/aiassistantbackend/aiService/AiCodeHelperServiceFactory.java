package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import asia.lynne.aiassistantbackend.aiService.factory.DynamicModelFactory;
import asia.lynne.aiassistantbackend.config.ModelConfigProperties;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 助手服务工厂
 * 配置 AI 服务、会话记忆和内容检索器
 * 支持多模型、流式对话、会话记忆持久化和用户独立的知识库检索
 *
 * @author LingLed
 * @version 1.0
 */
@Configuration
@EnableConfigurationProperties({
    AiCodeHelperServiceFactory.ChatMemoryProperties.class,
    ModelConfigProperties.class
})
public class AiCodeHelperServiceFactory {

    @Resource
    private DynamicModelFactory dynamicModelFactory;

    @Resource
    private ContentRetriever contentRetriever;

    @Resource
    private PersistentChatMemoryStore persistentChatMemoryStore;

    @Resource
    private ChatMemoryProperties chatMemoryProperties;

    /**
     * 存储所有 AI 服务实例
     * key: 模型名称 + "_" + 搜索状态
     * value: AiCodeHelperService 实例
     */
    private final Map<String, AiCodeHelperService> aiServices = new ConcurrentHashMap<>();

    /**
     * 初始化所有 AI 服务
     */
    @PostConstruct
    public void initializeAiServices() {
        // 初始化模型
        dynamicModelFactory.initializeModels();

        // 为每个模型创建 AI 服务
        Map<String, StreamingChatModel> streamingModels = dynamicModelFactory.getAllStreamingModels();

        streamingModels.forEach((modelKey, streamingModel) -> {
            try {
                AiCodeHelperService aiService = AiServices.builder(AiCodeHelperService.class)
                        .streamingChatModel(streamingModel)
                        .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                                .id(memoryId)
                                .maxMessages(chatMemoryProperties.getMaxMessages())
                                .chatMemoryStore(persistentChatMemoryStore)
                                .build())
                        .contentRetriever(contentRetriever)
                        .build();

                aiServices.put(modelKey, aiService);
            } catch (Exception e) {
                System.err.println("创建 AI 服务失败: " + modelKey);
                e.printStackTrace();
            }
        });

        System.out.println("AI 服务初始化完成，共 " + aiServices.size() + " 个服务实例");
    }

    /**
     * 获取 AI 服务
     *
     * @param modelName 模型名称
     * @param enableSearch 是否启用搜索
     * @return AiCodeHelperService 实例
     */
    public AiCodeHelperService getAiService(String modelName, boolean enableSearch) {
        String modelKey = modelName + "_" + (enableSearch ? "withSearch" : "withoutSearch");
        AiCodeHelperService aiService = aiServices.get(modelKey);
        
        if (aiService == null) {
            throw new IllegalArgumentException("未找到模型: " + modelName + " (enableSearch: " + enableSearch + ")");
        }
        
        return aiService;
    }

    /**
     * 获取所有 AI 服务
     *
     * @return AI 服务映射
     */
    public Map<String, AiCodeHelperService> getAllAiServices() {
        return new HashMap<>(aiServices);
    }

    /**
     * 获取默认 AI 服务（使用第一个可用的模型）
     *
     * @return AiCodeHelperService 实例
     */
    @Bean
    public AiCodeHelperService defaultAiCodeHelperService() {
        if (aiServices.isEmpty()) {
            throw new IllegalStateException("没有可用的 AI 服务");
        }
        return aiServices.values().iterator().next();
    }

    /**
     * 会话记忆配置属性
     * 从 application.yml 中读取配置
     */
    @Data
    @ConfigurationProperties(prefix = "chat.memory")
    public static class ChatMemoryProperties {
        /**
         * 保留的最大消息数量
         */
        private int maxMessages = 10;
    }
}