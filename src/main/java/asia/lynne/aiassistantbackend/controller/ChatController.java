package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.aiService.AiCodeHelperService;
import asia.lynne.aiassistantbackend.aiService.AiCodeHelperServiceFactory;
import asia.lynne.aiassistantbackend.aiService.PersistentChatMemoryStore;
import asia.lynne.aiassistantbackend.config.ModelConfigProperties;
import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.dto.ChatMessageRecord;
import asia.lynne.aiassistantbackend.dto.ModelInfo;
import asia.lynne.aiassistantbackend.dto.PageResponse;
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
import org.springframework.security.core.context.SecurityContextHolder;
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
 * <p>认证方式：
 * <ul>
 *   <li>方式 1：Authorization 头 - Authorization: Bearer &lt;token&gt;</li>
 *   <li>方式 2：Cookie - access_token=&lt;token&gt;</li>
 * </ul>
 *
 * <p>所有接口都需要认证（@PreAuthorize("isAuthenticated()")），
 * 未认证的请求将返回 403 Forbidden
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

    private final AiCodeHelperServiceFactory aiCodeHelperServiceFactory;
    private final PersistentChatMemoryStore persistentChatMemoryStore;
    private final ChatMessageMapper chatMessageMapper;
    private final SessionIdUtil sessionIdUtil;
    private final ModelConfigProperties modelConfigProperties;

    // 存储活跃的 TokenStream，用于取消
    private final Map<String, TokenStream> activeStreams = new ConcurrentHashMap<>();
    // 存储取消标志
    private final Map<String, AtomicBoolean> cancellationFlags = new ConcurrentHashMap<>();

    /**
     * 生成新的会话 ID
     * 用于前端创建新对话
     *
     * @return 会话 ID
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @PostMapping("/session-id")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> generateSessionId() {
        Long userId = getCurrentUserId();
        String sessionId = sessionIdUtil.generateSessionId(userId);
        log.info("用户 {} 生成新的 sessionId: {}", userId, sessionId);
        return ApiResponse.success(sessionId);
    }

    /**
     * 获取用户的历史会话列表（支持分页）
     *
     * @param page     页码（从 1 开始，默认 1）
     * @param pageSize 每页大小（默认 20，最大 100）
     * @return 分页会话列表，包含会话 ID、标题、消息数量、更新时间等信息
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @GetMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<SessionInfo>> getSessions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        Long userId = getCurrentUserId();

        // 参数校验
        if (page < 1) {
            page = 1;
        }
        if (pageSize < 1 || pageSize > 100) {
            pageSize = 20;
        }

        // 计算偏移量
        int offset = (page - 1) * pageSize;

        // 查询总数
        Long total = chatMessageMapper.countByUserId(userId);

        // 查询分页数据
        List<ChatMessageForStore> chatMessages = chatMessageMapper.findAllByUserIdWithPagination(userId, offset, pageSize);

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

        PageResponse<SessionInfo> pageResponse = PageResponse.of(page, pageSize, total, sessions);

        log.info("用户 {} 获取会话列表，第 {} 页，每页 {} 条，共 {} 条记录", userId, page, pageSize, total);
        return ApiResponse.success(pageResponse);
    }

    /**
     * 获取指定会话的历史聊天记录
     *
     * @param sessionId 会话 ID
     * @return 历史消息列表，包含消息类型（USER/AI）、内容和索引
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @GetMapping("/sessions/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ChatMessageRecord>> getSessionHistory(
            @PathVariable(required = false) String sessionId) {
        Long userId = getCurrentUserId();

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
     * 支持单个会话模式，适用于每个用户只有一个会话的场景
     *
     * <p>响应格式（SSE）：
     * <ul>
     *   <li>message: 流式内容片段</li>
     *   <li>done: 完成信号，包含 tokenUsage 和 finishReason</li>
     *   <li>error: 错误信息</li>
     * </ul>
     *
     * @param message      用户消息（不能为空）
     * @param model        模型名称（可选，默认使用第一个可用模型）
     * @param enableSearch 是否启用网络搜索（可选，默认 true）
     * @return SSE 流式响应
     * @throws RuntimeException 如果无法获取当前用户 ID 或没有可用模型
     */
    @PostMapping(value = "/stream", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SseEmitter streamChat(
            @RequestBody @NotBlank(message = "消息不能为空") String message,
            @RequestParam(required = false) String model,
            @RequestParam(required = false, defaultValue = "true") Boolean enableSearch) {

        // 从 SecurityContext 中获取用户 ID
        Long userId = getCurrentUserId();

        // 获取 AI 服务
        AiCodeHelperService aiCodeHelperService = getAiService(model, enableSearch);

        log.info("用户 {} 发送消息: {} (model: {}, enableSearch: {})", userId, message, model, enableSearch);

        // 生成唯一的 streamId
        String streamId = userId + ":" + System.currentTimeMillis();

        // 创建取消标志
        AtomicBoolean cancelled = new AtomicBoolean(false);
        cancellationFlags.put(streamId, cancelled);

        // 创建 SSE 发射器，超时时间 180 秒
        SseEmitter emitter = new SseEmitter(180000L);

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
     * 使用 user_id:session_id 作为 memoryId，适用于同一用户多个独立会话的场景
     *
     * <p>响应格式（SSE）：
     * <ul>
     *   <li>message: 流式内容片段</li>
     *   <li>done: 完成信号，包含 tokenUsage 和 finishReason</li>
     *   <li>error: 错误信息</li>
     * </ul>
     *
     * @param sessionId    会话 ID（不能为空）
     * @param message      用户消息（不能为空）
     * @param model        模型名称（可选，默认使用第一个可用模型）
     * @param enableSearch 是否启用网络搜索（可选，默认 true）
     * @return SSE 流式响应
     * @throws RuntimeException 如果无法获取当前用户 ID 或没有可用模型
     */
    @PostMapping(value = "/stream/{sessionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SseEmitter streamChatWithSession(
            @PathVariable @NotBlank(message = "会话 ID 不能为空") String sessionId,
            @RequestBody @NotBlank(message = "消息不能为空") String message,
            @RequestParam(required = false) String model,
            @RequestParam(required = false, defaultValue = "true") Boolean enableSearch) {

        Long userId = getCurrentUserId();

        // 获取 AI 服务
        AiCodeHelperService aiCodeHelperService = getAiService(model, enableSearch);

        log.info("用户 {} 在会话 {} 中发送消息: {} (model: {}, enableSearch: {})", userId, sessionId, message, model, enableSearch);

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
     * @return 操作结果，包含删除的消息数量
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @DeleteMapping("/clear")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> clearAllMessages() {
        Long userId = getCurrentUserId();
        int deleted = persistentChatMemoryStore.clearAllMessages(userId);
        return ApiResponse.success("成功清空 " + deleted + " 条会话消息");
    }

    /**
     * 删除指定会话的记忆
     *
     * @param sessionId 会话 ID
     * @return 操作结果，包含删除的消息数量
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @DeleteMapping("/memory/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> deleteSessionMemory(
            @PathVariable String sessionId) {
        Long userId = getCurrentUserId();
        int deleted = persistentChatMemoryStore.deleteByUserIdAndSessionId(userId, sessionId);
        return ApiResponse.success("成功删除会话 " + sessionId + " 的记忆，影响行数: " + deleted);
    }


    /**
     * 删除默认会话的记忆
     * 默认会话是使用 user_id 作为 memoryId 的会话
     *
     * @return 操作结果，包含删除的消息数量
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @DeleteMapping("/memory")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> deleteDefaultMemory() {
        Long userId = getCurrentUserId();
        int deleted = persistentChatMemoryStore.deleteByUserIdAndSessionId(userId, null);
        return ApiResponse.success("成功删除默认会话的记忆，影响行数: " + deleted);
    }


    /**
     * 获取可用的模型列表
     *
     * @return 模型列表，包含模型名称、显示名称、描述、温度参数、最大 token 数等信息
     */
    @GetMapping("/models")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ModelInfo>> getModels() {
        List<ModelConfigProperties.Model> models = modelConfigProperties.getModels();

        if (models == null || models.isEmpty()) {
            return ApiResponse.success(new ArrayList<>());
        }

        List<ModelInfo> modelInfos = new ArrayList<>();
        for (ModelConfigProperties.Model model : models) {
            ModelInfo modelInfo = ModelInfo.builder()
                    .name(model.getName())
                    .modelName(model.getModelName())
                    .description(model.getDescription())
                    .temperature(model.getTemperature())
                    .maxTokens(model.getMaxTokens())
                    .supportsSearch(true)
                    .build();

            modelInfos.add(modelInfo);
        }

        log.info("返回可用模型列表，共 {} 个模型", modelInfos.size());
        return ApiResponse.success(modelInfos);
    }


    /**
     * 获取 AI 服务
     *
     * @param model        模型名称（可选，如果为空则使用第一个可用模型）
     * @param enableSearch 是否启用搜索
     * @return AiCodeHelperService 实例
     * @throws IllegalArgumentException 如果没有可用的模型
     */

    private AiCodeHelperService getAiService(String model, Boolean enableSearch) {
        // 如果没有指定模型，使用第一个可用的模型
        if (model == null || model.trim().isEmpty()) {
            List<ModelConfigProperties.Model> models = modelConfigProperties.getModels();
            if (models != null && !models.isEmpty()) {
                for (ModelConfigProperties.Model m : models) {
                    model = m.getName();
                    break;
                }
            }
        }
        // 如果仍然没有找到模型，抛出异常
        if (model == null || model.trim().isEmpty()) {
            throw new IllegalArgumentException("没有可用的模型，请检查配置");
        }
        return aiCodeHelperServiceFactory.getAiService(model, enableSearch);
    }

    /**
     * 取消流式输出
     *
     * <p>用户只能取消属于自己会话的流式输出
     *
     * @param streamId 流式输出 ID（格式：userId:timestamp 或 userId:sessionId:timestamp）
     * @return 操作结果
     * @throws RuntimeException 如果无法获取当前用户 ID
     */
    @PostMapping("/cancel/{streamId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<String> cancelStream(
            @PathVariable String streamId) {

        Long userId = getCurrentUserId();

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
     * 从 SecurityContext 中获取当前用户 ID
     *
     * @return 用户 ID
     */
    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        }
        throw new RuntimeException("无法获取当前用户 ID，认证信息格式错误");
    }
}
