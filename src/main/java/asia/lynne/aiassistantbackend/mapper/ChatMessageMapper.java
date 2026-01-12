package asia.lynne.aiassistantbackend.mapper;

import asia.lynne.aiassistantbackend.entity.ChatMessageForStore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 会话消息 Mapper
 * 提供会话消息的数据库操作
 * 使用 XML Mapping 方式
 *
 * @author LingLed
 * @version 1.0
 */
@Mapper
public interface ChatMessageMapper {

    /**
     * 获取用户的会话消息
     *
     * @param userId    用户 ID
     * @param sessionId 会话 ID（可为 null）
     * @return 会话消息实体
     */
    ChatMessageForStore findByUserIdAndSessionId(@Param("userId") Long userId, @Param("sessionId") String sessionId);

    /**
     * 获取用户的所有会话
     *
     * @param userId 用户 ID
     * @return 会话列表
     */
    List<ChatMessageForStore> findAllByUserId(@Param("userId") Long userId);

    /**
     * 分页获取用户的会话列表
     *
     * @param userId   用户 ID
     * @param offset   偏移量
     * @param pageSize 每页大小
     * @return 会话列表
     */
    List<ChatMessageForStore> findAllByUserIdWithPagination(
            @Param("userId") Long userId,
            @Param("offset") Integer offset,
            @Param("pageSize") Integer pageSize);

    /**
     * 统计用户的会话总数
     *
     * @param userId 用户 ID
     * @return 会话总数
     */
    Long countByUserId(@Param("userId") Long userId);

    /**
     * 保存或更新会话消息
     * 使用 PostgreSQL 的 ON CONFLICT 语法实现 upsert
     *
     * @param chatMessageForStore 会话消息实体
     * @return 保存或更新后的实体
     */
    ChatMessageForStore saveOrUpdate(ChatMessageForStore chatMessageForStore);

    /**
     * 删除用户的会话消息
     *
     * @param userId    用户 ID
     * @param sessionId 会话 ID（可为 null）
     * @return 删除的行数
     */
    int deleteByUserIdAndSessionId(@Param("userId") Long userId, @Param("sessionId") String sessionId);

    /**
     * 清空用户的所有会话消息
     *
     * @param userId 用户 ID
     * @return 删除的行数
     */
    int deleteAllByUserId(@Param("userId") Long userId);
}