package asia.lynne.aiassistantbackend.config;

import asia.lynne.aiassistantbackend.util.CookieUtil;
import asia.lynne.aiassistantbackend.util.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT 认证过滤器
 * 从请求头或 Cookie 中提取 JWT Token，验证后设置到 SecurityContext
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // 记录请求路径，帮助调试
        String requestUri = request.getRequestURI();
        log.debug("处理请求: {}", requestUri);

        try {
            // 优先从 Authorization 头获取 Token
            String token = extractTokenFromHeader(request);

            // 如果头中没有，尝试从 Cookie 获取
            if (!StringUtils.hasText(token)) {
                token = extractTokenFromCookie(request);
            }

            // 如果有 Token 且未过期，进行认证
            if (StringUtils.hasText(token) && !jwtUtil.isTokenExpired(token)) {
                Long userId = jwtUtil.extractUserId(token);
                String role = jwtUtil.extractRole(token);

                // 创建认证对象
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userId, // principal 存储用户 ID（Long 类型）
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role))
                );

                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // 设置到 SecurityContext
                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("用户 {} 认证成功，角色: {}", userId, role);
            }
            // 如果没有 Token 或 Token 无效，不设置认证信息，继续执行过滤器链
            // 这样后续的 @PreAuthorize("isAuthenticated()") 会返回 401 而不是 500
        } catch (Exception e) {
            log.error("JWT 认证处理失败", e);
            // 不抛出异常，继续执行过滤器链
            // 这样未认证的请求会返回 401 而不是 500
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从 Authorization 头中提取 Token
     *
     * @param request HTTP 请求
     * @return JWT Token 或 null
     */
    private String extractTokenFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    /**
     * 从 Cookie 中提取 Token
     *
     * @param request HTTP 请求
     * @return JWT Token 或 null
     */
    private String extractTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        // 从 Cookie 中获取 access_token
        return CookieUtil.getCookieValue(cookies, "access_token");
    }
}