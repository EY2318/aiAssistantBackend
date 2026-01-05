package asia.lynne.aiassistantbackend.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错误码枚举
 */
@Getter
@AllArgsConstructor
public enum ErrorCode {

    // 通用错误码 1000-1999
    SUCCESS(200, "操作成功"),
    ERROR(500, "系统内部错误"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),

    // 用户相关错误码 2000-2999
    USER_NOT_FOUND(2001, "用户不存在"),
    USER_ALREADY_EXISTS(2002, "用户名已存在"),
    EMAIL_ALREADY_EXISTS(2003, "邮箱已被注册"),
    PASSWORD_ERROR(2004, "密码错误"),
    ACCOUNT_DISABLED(2005, "账户已被禁用"),
    USER_NOT_LOGIN(2006, "用户未登录"),

    // Token 相关错误码 3000-3999
    TOKEN_INVALID(3001, "Token 无效"),
    TOKEN_EXPIRED(3002, "Token 已过期"),
    REFRESH_TOKEN_INVALID(3003, "Refresh Token 无效或已过期"),
    REFRESH_TOKEN_NOT_FOUND(3004, "Refresh Token 不存在");

    private final Integer code;
    private final String message;
}