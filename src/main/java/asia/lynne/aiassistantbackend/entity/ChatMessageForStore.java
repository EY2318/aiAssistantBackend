package asia.lynne.aiassistantbackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话消息实体
 * 存储用户的会话消息历史
 *
 * @author LingLed
 * @version 1.0
 */
@Data
public class ChatMessageForStore {
    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 用户 ID，作为记忆隔离的标识
     */
    private Long userId;

    /**
     * 会话 ID（可选），用于同一用户的多会话支持
     */
    private String sessionId;

    /**
     * 消息 JSON 数据
     * 仅保存最近的 10 条消息，用于记忆窗口
     */
    private String messagesJson;

    /**
     * 当前保存的消息数量（记忆窗口大小）
     * 通常为 10，由 maxMessages 配置决定
     */
    private Integer messageCount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}