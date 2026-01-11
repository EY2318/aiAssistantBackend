package asia.lynne.aiassistantbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 聊天消息记录 DTO
 * 用于返回历史聊天记录
 *
 * @author LingLed
 * @version 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageRecord {
    /**
     * 消息类型：USER 或 AI
     */
    private String type;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息索引（在会话中的顺序）
     */
    private Integer index;
}
