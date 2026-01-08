package asia.lynne.aiassistantbackend.aiService;

import asia.lynne.aiassistantbackend.aiService.AiCodeHelperServiceFactory.ChatMemoryProperties;
import asia.lynne.aiassistantbackend.entity.ChatMessageForStore;
import asia.lynne.aiassistantbackend.mapper.ChatMessageMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 持久化会话记忆存储
 * 将用户会话消息持久化到 PostgreSQL 数据库
 * <p>
 * MemoryId 格式：
 * - 基础模式：直接使用 user_id（如：123）
 * - 扩展模式：使用 user_id:session_id（如：123:session-001）
 * <p>
 * 存储策略：
 * - chat_messages 表：保存最近的 maxMessages 条消息（记忆窗口）
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PersistentChatMemoryStore implements ChatMemoryStore {

    private final ChatMessageMapper chatMessageMapper;

    @Resource
    private ChatMemoryProperties chatMemoryProperties;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        try {
            // 解析 memoryId
            MemoryIdInfo info = parseMemoryId(memoryId);

            // 从数据库获取消息
            ChatMessageForStore chatMessage = chatMessageMapper.findByUserIdAndSessionId(
                    info.userId(),
                    info.sessionId()
            );

            if (chatMessage == null || chatMessage.getMessagesJson() == null) {
                log.debug("未找到用户 {} 的会话消息", info.userId());
                return List.of();
            }

            // 反序列化消息
            List<ChatMessage> messages = dev.langchain4j.data.message.ChatMessageDeserializer.messagesFromJson(
                    chatMessage.getMessagesJson()
            );
            log.debug("成功加载用户 {} 的 {} 条消息", info.userId(), messages.size());

            return messages;
        } catch (Exception e) {
            log.error("获取会话消息失败，memoryId: {}", memoryId, e);
            return List.of();
        }
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        try {
            // 解析 memoryId
            MemoryIdInfo info = parseMemoryId(memoryId);

            // 序列化消息（只保存最近的 maxMessages 条）
            String messagesJson = dev.langchain4j.data.message.ChatMessageSerializer.messagesToJson(messages);

            // 创建或更新数据库记录
            ChatMessageForStore chatMessageForStore = new ChatMessageForStore();
            chatMessageForStore.setUserId(info.userId());
            chatMessageForStore.setSessionId(info.sessionId());
            chatMessageForStore.setMessagesJson(messagesJson);
            chatMessageForStore.setMessageCount(messages.size());

            chatMessageMapper.saveOrUpdate(chatMessageForStore);

            log.debug("成功保存用户 {} 的 {} 条消息", info.userId(), messages.size());
        } catch (Exception e) {
            log.error("更新会话消息失败，memoryId: {}", memoryId, e);
            throw new RuntimeException("保存会话消息失败", e);
        }
    }

    @Override
    public void deleteMessages(Object memoryId) {
        try {
            // 解析 memoryId
            MemoryIdInfo info = parseMemoryId(memoryId);

            // 删除数据库记录
            int deleted = chatMessageMapper.deleteByUserIdAndSessionId(info.userId(), info.sessionId());

            log.debug("成功删除用户 {} 的会话消息，影响行数: {}", info.userId(), deleted);
        } catch (Exception e) {
            log.error("删除会话消息失败，memoryId: {}", memoryId, e);
            throw new RuntimeException("删除会话消息失败", e);
        }
    }

    /**
     * 解析 memoryId
     * 支持两种格式：
     * 1. 简单格式：user_id（如：123）
     * 2. 扩展格式：user_id:session_id（如：123:session-001）
     */
    private MemoryIdInfo parseMemoryId(Object memoryId) {
        String memoryIdStr = memoryId.toString();

        if (memoryIdStr.contains(":")) {
            // 扩展格式：user_id:session_id
            String[] parts = memoryIdStr.split(":", 2);
            Long userId = Long.parseLong(parts[0]);
            String sessionId = parts[1];
            return new MemoryIdInfo(userId, sessionId);
        } else {
            // 简单格式：user_id
            Long userId = Long.parseLong(memoryIdStr);
            return new MemoryIdInfo(userId, null);
        }
    }

    /**
     * 清空指定用户的所有会话消息
     *
     * @param userId 用户 ID
     * @return 删除的行数
     */
    public int clearAllMessages(Long userId) {
        try {
            int deleted = chatMessageMapper.deleteAllByUserId(userId);
            log.info("成功清空用户 {} 的所有会话消息，影响行数: {}", userId, deleted);
            return deleted;
        } catch (Exception e) {
            log.error("清空用户 {} 的所有会话消息失败", userId, e);
            throw new RuntimeException("清空会话消息失败", e);
        }
    }

    /**
     * 删除指定用户和会话的消息
     *
     * @param userId    用户 ID
     * @param sessionId 会话 ID（如果为 null，则删除默认会话）
     * @return 删除的行数
     */
    public int deleteByUserIdAndSessionId(Long userId, String sessionId) {
        try {
            int deleted = chatMessageMapper.deleteByUserIdAndSessionId(userId, sessionId);
            log.info("成功删除用户 {} 的会话 {} 的消息，影响行数: {}", userId, sessionId, deleted);
            return deleted;
        } catch (Exception e) {
            log.error("删除用户 {} 的会话 {} 的消息失败", userId, sessionId, e);
            throw new RuntimeException("删除会话消息失败", e);
        }
    }

    /**
     * MemoryId 信息记录
     */
    private record MemoryIdInfo(Long userId, String sessionId) {
    }
}