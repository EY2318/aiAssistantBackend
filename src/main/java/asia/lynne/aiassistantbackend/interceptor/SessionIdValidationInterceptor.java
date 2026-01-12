package asia.lynne.aiassistantbackend.interceptor;

import asia.lynne.aiassistantbackend.util.SessionIdUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * SessionId 校验拦截器
 * 校验 sessionId 是否由后端生成
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Component
public class SessionIdValidationInterceptor implements HandlerInterceptor {

    @Autowired
    private SessionIdUtil sessionIdUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 如果是异步请求或响应已经提交，放行
        if (request.isAsyncStarted() || response.isCommitted()) {
            return true;
        }
        
        // 从路径中提取 sessionId
        String sessionId = extractSessionId(request.getRequestURI());
        
        // 如果路径中没有 sessionId，放行
        if (sessionId == null) {
            return true;
        }
        
        // 获取当前用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            log.warn("用户未登录，拒绝访问 sessionId: {}", sessionId);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录\",\"data\":null}");
            return false;
        }
        
        try {
            Long userId = Long.parseLong(authentication.getName());
            
            // 验证 sessionId 是否有效且属于当前用户
            if (!sessionIdUtil.isValidSessionIdForUser(sessionId, userId)) {
                log.warn("无效的 sessionId: {}, 用户: {}", sessionId, userId);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":403,\"message\":\"无效的会话 ID\",\"data\":null}");
                return false;
            }
            
            return true;
        } catch (NumberFormatException e) {
            log.error("无法解析用户 ID: {}", authentication.getName(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":500,\"message\":\"服务器错误\",\"data\":null}");
            return false;
        }
    }
    
    /**
     * 从请求路径中提取 sessionId
     *
     * @param uri 请求 URI
     * @return sessionId 或 null
     */
    private String extractSessionId(String uri) {
        // 匹配模式: /api/chat/stream/{sessionId} 或 /api/chat/sessions/{sessionId}
        if (uri.matches(".*/api/chat/stream/[^/]+")) {
            String[] parts = uri.split("/");
            return parts[parts.length - 1];
        }
        if (uri.matches(".*/api/chat/sessions/[^/]+")) {
            String[] parts = uri.split("/");
            return parts[parts.length - 1];
        }
        return null;
    }
}
