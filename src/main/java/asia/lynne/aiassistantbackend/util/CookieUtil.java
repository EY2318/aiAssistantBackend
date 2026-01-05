package asia.lynne.aiassistantbackend.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;

/**
 * Cookie 工具类
 */
public class CookieUtil {

    /**
     * 设置 Access Token Cookie
     * @param response HTTP 响应
     * @param token Access Token
     * @param maxAge 有效期（秒）
     */
    public static void setAccessTokenCookie(HttpServletResponse response, String token, int maxAge) {
        Cookie cookie = createCookie("access_token", token, maxAge);
        setSameSite(cookie, "Strict");
        response.addCookie(cookie);
    }

    /**
     * 设置 Refresh Token Cookie
     * @param response HTTP 响应
     * @param token Refresh Token
     * @param maxAge 有效期（秒）
     */
    public static void setRefreshTokenCookie(HttpServletResponse response, String token, int maxAge) {
        Cookie cookie = createCookie("refresh_token", token, maxAge);
        setSameSite(cookie, "Strict");
        response.addCookie(cookie);
    }

    /**
     * 清除 Access Token Cookie
     * @param response HTTP 响应
     */
    public static void clearAccessTokenCookie(HttpServletResponse response) {
        Cookie cookie = createCookie("access_token", "", 0);
        setSameSite(cookie, "Strict");
        response.addCookie(cookie);
    }

    /**
     * 清除 Refresh Token Cookie
     * @param response HTTP 响应
     */
    public static void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = createCookie("refresh_token", "", 0);
        setSameSite(cookie, "Strict");
        response.addCookie(cookie);
    }

    /**
     * 清除所有 Token Cookie
     * @param response HTTP 响应
     */
    public static void clearAllTokenCookies(HttpServletResponse response) {
        clearAccessTokenCookie(response);
        clearRefreshTokenCookie(response);
    }

    /**
     * 创建 Cookie
     * @param name Cookie 名称
     * @param value Cookie 值
     * @param maxAge 有效期（秒）
     * @return Cookie 对象
     */
    private static Cookie createCookie(String name, String value, int maxAge) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);  // 防止 XSS 攻击，JavaScript 无法读取
        cookie.setSecure(false);    // 生产环境设置为 true，只在 HTTPS 下传输
        cookie.setPath("/");        // 对整个应用有效
        cookie.setMaxAge(maxAge);   // 有效期
        return cookie;
    }

    /**
     * 使用反射设置 SameSite 属性
     * @param cookie Cookie 对象
     * @param sameSite SameSite 值
     */
    private static void setSameSite(Cookie cookie, String sameSite) {
        try {
            Method setSameSiteMethod = Cookie.class.getMethod("setSameSite", String.class);
            setSameSiteMethod.invoke(cookie, sameSite);
        } catch (Exception e) {
            // 如果方法不存在，忽略错误（旧版本 Servlet 不支持）
        }
    }

    /**
     * 从 Cookie 数组中获取指定名称的 Cookie 值
     * @param cookies Cookie 数组
     * @param name Cookie 名称
     * @return Cookie 值，如果不存在则返回 null
     */
    public static String getCookieValue(Cookie[] cookies, String name) {
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}