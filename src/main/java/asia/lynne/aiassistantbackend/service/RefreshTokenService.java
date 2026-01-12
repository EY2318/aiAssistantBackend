package asia.lynne.aiassistantbackend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REFRESH_TOKEN_PREFIX = "refresh_token:";
    private static final String USER_REFRESH_TOKEN_PREFIX = "user_refresh_token:";

    public void saveRefreshToken(Long userId, String token, Duration expiration) {
        String tokenKey = REFRESH_TOKEN_PREFIX + token;
        String userKey = USER_REFRESH_TOKEN_PREFIX + userId;

        redisTemplate.opsForValue().set(tokenKey, userId, expiration);
        redisTemplate.opsForValue().set(userKey, token, expiration);
    }

    public Long getUserIdByToken(String token) {
        String key = REFRESH_TOKEN_PREFIX + token;
        Object userId = redisTemplate.opsForValue().get(key);
        if (userId == null) {
            return null;
        }
        if (userId instanceof Long) {
            return (Long) userId;
        } else if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        } else if (userId instanceof String) {
            return Long.parseLong((String) userId);
        }
        throw new IllegalArgumentException("Invalid userId type: " + userId.getClass());
    }

    public String getTokenByUserId(Long userId) {
        String key = USER_REFRESH_TOKEN_PREFIX + userId;
        Object token = redisTemplate.opsForValue().get(key);
        return token != null ? (String) token : null;
    }

    public void deleteToken(String token) {
        String tokenKey = REFRESH_TOKEN_PREFIX + token;
        Long userId = getUserIdByToken(token);
        if (userId != null) {
            String userKey = USER_REFRESH_TOKEN_PREFIX + userId;
            redisTemplate.delete(userKey);
        }
        redisTemplate.delete(tokenKey);
    }

    public void deleteAllUserTokens(Long userId) {
        String userKey = USER_REFRESH_TOKEN_PREFIX + userId;
        String token = getTokenByUserId(userId);
        if (token != null) {
            String tokenKey = REFRESH_TOKEN_PREFIX + token;
            redisTemplate.delete(tokenKey);
        }
        redisTemplate.delete(userKey);
    }

    public boolean exists(String token) {
        String key = REFRESH_TOKEN_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}