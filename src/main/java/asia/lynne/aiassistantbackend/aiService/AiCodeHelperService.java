package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.memory.ChatMemoryAccess;
import dev.langchain4j.service.TokenStream;

import java.util.List;

/**
 * AI 助手服务接口
 * 支持流式对话和会话记忆
 *
 * @author LingLed
 * @version 1.0
 */
//@AiService
public interface AiCodeHelperService extends ChatMemoryAccess {
    //继承ChatMemoryAccess后可以访问对象方法获取历史对话,可以清除历史对话等

    /**
     * 流式对话
     * 返回 TokenStream 对象，支持流式响应
     *
     * @param memoryId 记忆 ID（用户 ID 或 用户ID:会话ID）
     * @param message  用户消息
     * @return TokenStream 流式响应对象
     */
//    @SystemMessage(fromResource = "/prompt.txt")
    TokenStream chat(@MemoryId String memoryId, @UserMessage String message);
}
