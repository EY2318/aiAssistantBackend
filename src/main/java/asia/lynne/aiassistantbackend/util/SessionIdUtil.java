package asia.lynne.aiassistantbackend.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * SessionId 工具类
 * 用于生成和验证 sessionId
 * 使用 JWT 无状态方式，无需存储到数据库或缓存
 * sessionId 仅用于标记用户的多个 AI 聊天记录会话
 *
 * @author LingLed
 * @version 1.0
 */
@Component
public class SessionIdUtil {

    private static final String SECRET_KEY = "session-id-secret-key-must-be-at-least-256-bits-long-for-hs256-algorithm";

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成新的 sessionId
     * 使用 JWT 生成包含用户信息的 token
     *
     * @param userId 用户 ID
     * @return sessionId
     */
    public String generateSessionId(Long userId) {
        return Jwts.builder()
                .subject(userId.toString())
                .claim("type", "session")
                .claim("uuid", UUID.randomUUID().toString())
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 验证 sessionId 是否有效
     *
     * @param sessionId 会话 ID
     * @return 是否有效
     */
    public boolean isValidSessionId(String sessionId) {
        if (sessionId == null || sessionId.isEmpty()) {
            return false;
        }

        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(sessionId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 验证 sessionId 是否属于指定用户
     *
     * @param sessionId 会话 ID
     * @param userId    用户 ID
     * @return 是否属于该用户
     */
    public boolean isValidSessionIdForUser(String sessionId, Long userId) {
        if (sessionId == null || sessionId.isEmpty()) {
            return false;
        }

        try {
            String subject = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(sessionId)
                    .getPayload()
                    .getSubject();

            return userId.toString().equals(subject);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从 sessionId 中提取用户 ID
     *
     * @param sessionId 会话 ID
     * @return 用户 ID
     */
    public Long extractUserId(String sessionId) {
        if (sessionId == null || sessionId.isEmpty()) {
            return null;
        }

        try {
            String subject = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(sessionId)
                    .getPayload()
                    .getSubject();

            return Long.parseLong(subject);
        } catch (Exception e) {
            return null;
        }
    }
}
