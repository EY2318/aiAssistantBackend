package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.aiService.AiCodeHelperService;
import asia.lynne.aiassistantbackend.aiService.PersistentChatMemoryStore;
import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.dto.ChatMessageRecord;
import asia.lynne.aiassistantbackend.dto.SessionInfo;
import asia.lynne.aiassistantbackend.entity.ChatMessageForStore;
import asia.lynne.aiassistantbackend.mapper.ChatMessageMapper;
import asia.lynne.aiassistantbackend.util.SessionIdUtil;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.TokenStream;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 聊天控制器
 * 提供流式对话接口，支持会话记忆持久化
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Validated
public class ChatController {

    private final AiCodeHelperService aiCodeHelperService;
    private final PersistentChatMemoryStore persistentChatMemoryStore;
    private final ChatMessageMapper chatMessageMapper;
    private final SessionIdUtil sessionIdUtil;

    // 存储活跃的 TokenStream，用于取消
    private final Map<String, TokenStream> activeStreams = new ConcurrentHashMap<>();
    // 存储取消标志
    private final Map<String, AtomicBoolean> cancellationFlags = new ConcurrentHashMap<>();

    /**
     * 生成新的会话 ID
     * 用于前端创建新对话
     *
     * @param userDetails 用户认证信息
     * @return 会话 ID
     */
    @PostMapping("/session-id")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> generateSessionId(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromUserDetails(userDetails);
        String sessionId = sessionIdUtil.generateSessionId(userId);
        log.info("用户 {} 生成新的 sessionId: {}", userId, sessionId);
        return ApiResponse.success(sessionId);
    }

    /**
     * 获取用户的历史会话列表
     *
     * @param userDetails 用户认证信息
     * @return 会话列表
     */
    @GetMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<SessionInfo>> getSessions(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromUserDetails(userDetails);

        // 查询用户的所有会话
        List<ChatMessageForStore> chatMessages = chatMessageMapper.findAllByUserId(userId);

        List<SessionInfo> sessions = new ArrayList<>();

        for (ChatMessageForStore chatMessage : chatMessages) {
            String sessionId = chatMessage.getSessionId();
            
            // 解析消息 JSON
            List<ChatMessage> messages = ChatMessageDeserializer.messagesFromJson(chatMessage.getMessagesJson());
            
            // 提取第一条 UserMessage 作为标题
            String title = null;
            for (ChatMessage message : messages) {
                if (message instanceof UserMessage) {
                    title = ((UserMessage) message).singleText();
                    // 截断标题，最多 50 个字符
                    if (title != null && title.length() > 50) {
                        title = title.substring(0, 50) + "...";
                    }
                    break;
                }
            }

            // 如果没有 UserMessage，使用 sessionId 作为标题
            if (title == null) {
                title = sessionId != null ? sessionId : "默认会话";
            }

            SessionInfo sessionInfo = SessionInfo.builder()
                    .sessionId(sessionId)
                    .title(title)
                    .messageCount(chatMessage.getMessageCount())
                    .updatedAt(chatMessage.getUpdatedAt())
                    .createdAt(chatMessage.getCreatedAt())
                    .build();

            sessions.add(sessionInfo);
        }

        log.info("用户 {} 获取会话列表，共 {} 个会话", userId, sessions.size());
        return ApiResponse.success(sessions);
    }

    /**
     * 获取指定会话的历史聊天记录
     *
     * @param sessionId   会话 ID（可选，不提供则获取默认会话）
     * @param userDetails 用户认证信息
     * @return 历史消息列表
     */
    @GetMapping("/sessions/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ChatMessageRecord>> getSessionHistory(
            @PathVariable(required = false) String sessionId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromUserDetails(userDetails);

        // 查询指定会话的消息
        ChatMessageForStore chatMessage = chatMessageMapper.findByUserIdAndSessionId(userId, sessionId);

        if (chatMessage == null) {
            log.info("会话 {} 不存在", sessionId);
            return ApiResponse.success(new ArrayList<>());
        }

        // 解析消息 JSON
        List<ChatMessage> messages = ChatMessageDeserializer.messagesFromJson(chatMessage.getMessagesJson());

        // 转换为 DTO 格式
        List<ChatMessageRecord> records = new ArrayList<>();
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage message = messages.get(i);
            String type;
            String content;

            if (message instanceof UserMessage) {
                type = "USER";
                content = ((UserMessage) message).singleText();
            } else if (message instanceof AiMessage) {
                type = "AI";
                content = ((AiMessage) message).text();
            } else {
                log.warn("未知消息类型: {}", message.getClass().getSimpleName());
                continue;
            }

            ChatMessageRecord record = ChatMessageRecord.builder()
                    .type(type)
                    .content(content)
                    .index(i)
                    .build();

            records.add(record);
        }

        log.info("用户 {} 获取会话 {} 的历史记录，共 {} 条消息", userId, sessionId, records.size());
        return ApiResponse.success(records);
    }

    /**
     * 流式对话（使用 user_id 作为 memoryId）
     * 支持单个会话模式
     *
     * @param message   用户消息
     * @param userDetails 用户认证信息
     * @return SSE 流式响应
     */
    @PostMapping(value = "/stream", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SseEmitter streamChat(
            @RequestBody @NotBlank(message = "消息不能为空") String message,
            @AuthenticationPrincipal UserDetails userDetails) {

        // 从 UserDetails 中获取用户 ID
        Long userId = getUserIdFromUserDetails(userDetails);

        log.info("用户 {} 发送消息: {}", userId, message);

        // 生成唯一的 streamId
        String streamId = userId + ":" + System.currentTimeMillis();

        // 创建取消标志
        AtomicBoolean cancelled = new AtomicBoolean(false);
        cancellationFlags.put(streamId, cancelled);

        // 创建 SSE 发射器，超时时间 30 秒
        SseEmitter emitter = new SseEmitter(30000L);

        // 清理资源
        emitter.onCompletion(() -> {
            cleanup(streamId);
            log.debug("流式对话完成，streamId: {}", streamId);
        });

        emitter.onTimeout(() -> {
            cleanup(streamId);
            log.debug("流式对话超时，streamId: {}", streamId);
        });

        emitter.onError((ex) -> {
            cleanup(streamId);
            log.error("流式对话错误，streamId: {}", streamId, ex);
        });

        // 直接使用 user_id 作为 memoryId
        String memoryId = String.valueOf(userId);

        try {
            // 调用流式对话服务，使用 TokenStream 的正确方法
            TokenStream tokenStream = aiCodeHelperService.chat(memoryId, message);

            // 存储 TokenStream 用于取消
            activeStreams.put(streamId, tokenStream);

            tokenStream
                    .onPartialResponseWithContext((partialResponse, context) -> {
                        // 检查是否被取消
                        if (cancelled.get()) {
                            log.info("用户取消流式输出，streamId: {}", streamId);
                            context.streamingHandle().cancel();
                            return;
                        }

                        try {
                            // 发送流式内容
                            emitter.send(SseEmitter.event()
                                    .data(partialResponse.text())
                                    .name("message"));
                        } catch (IOException e) {
                            log.error("发送 SSE 消息失败", e);
                            cancelled.set(true);
                            emitter.completeWithError(e);
                        }
                    })
                    .onCompleteResponse(response -> {
                        try {
                            // 发送完成信号
                            emitter.send(SseEmitter.event()
                                    .data(Map.of(
                                        "tokenUsage", response.tokenUsage(),
                                        "finishReason", response.finishReason()
                                    ))
                                    .name("done"));
                            emitter.complete();
                            log.info("用户 {} 的对话完成", userId);
                        } catch (IOException e) {
                            log.error("发送完成信号失败", e);
                            emitter.completeWithError(e);
                        }
                    })
                    .onError(error -> {
                        log.error("对话发生错误，用户: {}", userId, error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("错误: " + error.getMessage())
                                    .name("error"));
                        } catch (IOException e) {
                            log.error("发送错误消息失败", e);
                        }
                        emitter.completeWithError(error);
                    })
                    .start(); // 启动流式响应
        } catch (Exception e) {
            log.error("流式对话初始化失败，用户: {}", userId, e);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    /**
     * 流式对话（支持多会话）
     * 使用 user_id:session_id 作为 memoryId
     *
     * @param sessionId 会话 ID
     * @param message   用户消息
     * @param userDetails 用户认证信息
     * @return SSE 流式响应
     */
    @PostMapping(value = "/stream/{sessionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SseEmitter streamChatWithSession(
            @PathVariable @NotBlank(message = "会话 ID 不能为空") String sessionId,
            @RequestBody @NotBlank(message = "消息不能为空") String message,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = getUserIdFromUserDetails(userDetails);

        log.info("用户 {} 在会话 {} 中发送消息: {}", userId, sessionId, message);

        // 生成唯一的 streamId
        String streamId = userId + ":" + sessionId + ":" + System.currentTimeMillis();

        // 创建取消标志
        AtomicBoolean cancelled = new AtomicBoolean(false);
        cancellationFlags.put(streamId, cancelled);

        SseEmitter emitter = new SseEmitter(30000L);

        // 清理资源
        emitter.onCompletion(() -> {
            cleanup(streamId);
            log.debug("流式对话完成，streamId: {}", streamId);
        });

        emitter.onTimeout(() -> {
            cleanup(streamId);
            log.debug("流式对话超时，streamId: {}", streamId);
        });

        emitter.onError((ex) -> {
            cleanup(streamId);
            log.error("流式对话错误，streamId: {}", streamId, ex);
        });

        // 使用 user_id:session_id 作为 memoryId（字符串形式）
        String memoryId = userId + ":" + sessionId;

        try {
            TokenStream tokenStream = aiCodeHelperService.chat(memoryId, message);

            // 存储 TokenStream 用于取消
            activeStreams.put(streamId, tokenStream);

            tokenStream
                    .onPartialResponseWithContext((partialResponse, context) -> {
                        // 检查是否被取消
                        if (cancelled.get()) {
                            log.info("用户取消流式输出，streamId: {}", streamId);
                            context.streamingHandle().cancel();
                            return;
                        }

                        try {
                            emitter.send(SseEmitter.event()
                                    .data(partialResponse.text())
                                    .name("message"));
                        } catch (IOException e) {
                            log.error("发送 SSE 消息失败", e);
                            cancelled.set(true);
                            emitter.completeWithError(e);
                        }
                    })
                    .onCompleteResponse(response -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data(Map.of(
                                        "tokenUsage", response.tokenUsage(),
                                        "finishReason", response.finishReason()
                                    ))
                                    .name("done"));
                            emitter.complete();
                            log.info("用户 {} 在会话 {} 的对话完成", userId, sessionId);
                        } catch (IOException e) {
                            log.error("发送完成信号失败", e);
                            emitter.completeWithError(e);
                        }
                    })
                    .onError(error -> {
                        log.error("对话发生错误，用户: {}, 会话: {}", userId, sessionId, error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("错误: " + error.getMessage())
                                    .name("error"));
                        } catch (IOException e) {
                            log.error("发送错误消息失败", e);
                        }
                        emitter.completeWithError(error);
                    })
                    .start(); // 启动流式响应
        } catch (Exception e) {
            log.error("流式对话初始化失败，用户: {}, 会话: {}", userId, sessionId, e);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    /**
     * 清空当前用户的所有会话消息
     *
     * @param userDetails 用户认证信息
     * @return 操作结果
     */
    @DeleteMapping("/clear")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> clearAllMessages(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromUserDetails(userDetails);
        int deleted = persistentChatMemoryStore.clearAllMessages(userId);
        return ApiResponse.success("成功清空 " + deleted + " 条会话消息");
    }

    /**

         * 删除指定会话的记忆

         *

         * @param sessionId   会话 ID（可选，如果不提供则删除默认会话）

         * @param userDetails 用户认证信息

         * @return 操作结果

         */

        @DeleteMapping("/memory/{sessionId}")

        @PreAuthorize("isAuthenticated()")

        public ApiResponse<String> deleteSessionMemory(

                @PathVariable String sessionId,

                @AuthenticationPrincipal UserDetails userDetails) {

            Long userId = getUserIdFromUserDetails(userDetails);

            int deleted = persistentChatMemoryStore.deleteByUserIdAndSessionId(userId, sessionId);

            return ApiResponse.success("成功删除会话 " + sessionId + " 的记忆，影响行数: " + deleted);

        }

    

        /**

         * 删除默认会话的记忆

         *

         * @param userDetails 用户认证信息

         * @return 操作结果

         */

        @DeleteMapping("/memory")

        @PreAuthorize("isAuthenticated()")

        public ApiResponse<String> deleteDefaultMemory(@AuthenticationPrincipal UserDetails userDetails) {

            Long userId = getUserIdFromUserDetails(userDetails);

            int deleted = persistentChatMemoryStore.deleteByUserIdAndSessionId(userId, null);

            return ApiResponse.success("成功删除默认会话的记忆，影响行数: " + deleted);

        }

    /**
     * 取消流式输出
     *
     * @param streamId   流式输出 ID
     * @param userDetails 用户认证信息
     * @return 操作结果
     */
    @PostMapping("/cancel/{streamId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> cancelStream(
            @PathVariable String streamId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = getUserIdFromUserDetails(userDetails);

        // 验证 streamId 是否属于当前用户
        if (!streamId.startsWith(userId + ":")) {
            return ApiResponse.error("无权取消该流式输出");
        }

        // 设置取消标志
        AtomicBoolean cancelled = cancellationFlags.get(streamId);
        if (cancelled != null) {
            cancelled.set(true);
            log.info("用户请求取消流式输出，streamId: {}", streamId);
            return ApiResponse.success("取消请求已发送");
        }

        return ApiResponse.error("未找到对应的流式输出");
    }

    /**
     * 清理资源
     *
     * @param streamId 流式输出 ID
     */
    private void cleanup(String streamId) {
        activeStreams.remove(streamId);
        cancellationFlags.remove(streamId);
    }

    /**
     * 从 UserDetails 中提取用户 ID
     * 这里假设 username 存储的是用户 ID
     * 如果你的 UserDetails 实现不同，请修改此方法
     *
     * @param userDetails 用户认证信息
     * @return 用户 ID
     */
    private Long getUserIdFromUserDetails(UserDetails userDetails) {
        try {
            return Long.parseLong(userDetails.getUsername());
        } catch (NumberFormatException e) {
            log.error("无法从 UserDetails 中解析用户 ID: {}", userDetails.getUsername(), e);
            throw new RuntimeException("用户 ID 格式错误", e);
        }
    }
}
