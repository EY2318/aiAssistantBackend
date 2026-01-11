package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 助手服务工厂
 * 配置 AI 服务、会话记忆和内容检索器
 * 支持流式对话、会话记忆持久化和用户独立的知识库检索
 *
 * @author LingLed
 * @version 1.0
 */
@Configuration
@EnableConfigurationProperties(AiCodeHelperServiceFactory.ChatMemoryProperties.class)
public class AiCodeHelperServiceFactory {

    @Resource(name = "qwenStreamingChatModelWithSearch")
    private StreamingChatModel qwenStreamingChatModel;

    @Resource
    private ContentRetriever contentRetriever;

    @Resource
    private PersistentChatMemoryStore persistentChatMemoryStore;

    @Resource
    private ChatMemoryProperties chatMemoryProperties;

    @Bean
    public AiCodeHelperService aiCodeHelperService() {
        return AiServices.builder(AiCodeHelperService.class)
                .streamingChatModel(qwenStreamingChatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(chatMemoryProperties.getMaxMessages())
                        .chatMemoryStore(persistentChatMemoryStore)
                        .build())
                .contentRetriever(contentRetriever)
                .build();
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
