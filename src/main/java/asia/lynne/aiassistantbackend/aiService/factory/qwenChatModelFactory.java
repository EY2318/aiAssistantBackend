package asia.lynne.aiassistantbackend.aiService.factory;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * @author LingLed
 * @version 1.0
 */
@Configuration
public class qwenChatModelFactory {

    @Value("${langchain4j.community.dashscope.chat-model.api-key}")
    private String apiKey;

    @Bean(value = "qwenStreamingChatModelWithSearch")
    public StreamingChatModel qwenStreamingChatModelWithSearch() {
        return QwenStreamingChatModel.builder()
                .apiKey(apiKey)
                .modelName("qwen-max")
                .enableSearch(true)
                .temperature(0.7f)
                .maxTokens(4096)
                .stops(List.of())//遇到列表中的词就停止生成
                .build();
    }

    @Bean(value = "qwenStreamingChatModelWithoutSearch")
    public StreamingChatModel qwenStreamingChatModelWithoutSearch() {
        return QwenStreamingChatModel.builder()
                .apiKey(apiKey)
                .modelName("qwen-max")
                .enableSearch(false)
                .temperature(0.7f)
                .maxTokens(4096)
                .stops(List.of())//遇到列表中的词就停止生成
                .build();
    }
    @Bean(value = "qwenChatModelWithSearch")
    public ChatModel qwenChatModelWithSearch() {
        return QwenChatModel.builder()
                .apiKey(apiKey)
                .modelName("qwen-max")
                .enableSearch(true)
                .temperature(0.7f)
                .maxTokens(4096)
                .stops(List.of())//遇到列表中的词就停止生成
                .build();
    }

    @Bean(value = "qwenChatModelWithoutSearch")
    public ChatModel qwenChatModelWithoutSearch() {
        return QwenChatModel.builder()
                .apiKey(apiKey)
                .modelName("qwen-max")
                .enableSearch(false)
                .temperature(0.7f)
                .maxTokens(4096)
                .stops(List.of())//遇到列表中的词就停止生成
                .build();
    }
}
