package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.aiService.AiCodeHelperService;
import asia.lynne.aiassistantbackend.aiService.PersistentChatMemoryStore;
import asia.lynne.aiassistantbackend.dto.ApiResponse;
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

        // 创建 SSE 发射器，超时时间 30 秒
        SseEmitter emitter = new SseEmitter(30000L);

        // 直接使用 user_id 作为 memoryId
        int memoryId = userId.intValue();

        try {
            // 调用流式对话服务，使用 TokenStream 的正确方法
            aiCodeHelperService.chat(memoryId, message)
                    .onPartialResponse(content -> {
                        try {
                            // 发送流式内容
                            emitter.send(SseEmitter.event()
                                    .data(content)
                                    .name("message"));
                        } catch (IOException e) {
                            log.error("发送 SSE 消息失败", e);
                            emitter.completeWithError(e);
                        }
                    })
                    .onCompleteResponse(response -> {
                        try {
                            // 发送完成信号
                            emitter.send(SseEmitter.event()
                                    .data("[DONE]")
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

        SseEmitter emitter = new SseEmitter(30000L);

        // 使用 user_id:session_id 作为 memoryId
        String memoryId = userId + ":" + sessionId;

        try {
            aiCodeHelperService.chat(Integer.parseInt(memoryId.split(":")[0]), message)
                    .onPartialResponse(content -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data(content)
                                    .name("message"));
                        } catch (IOException e) {
                            log.error("发送 SSE 消息失败", e);
                            emitter.completeWithError(e);
                        }
                    })
                    .onCompleteResponse(response -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("[DONE]")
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
     * @param sessionId 会话 ID（可选，如果不提供则删除默认会话）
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