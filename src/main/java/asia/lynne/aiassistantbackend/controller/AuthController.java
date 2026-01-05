package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.dto.LoginRequest;
import asia.lynne.aiassistantbackend.dto.RegisterRequest;
import asia.lynne.aiassistantbackend.dto.TokenResponse;
import asia.lynne.aiassistantbackend.service.AuthService;
import asia.lynne.aiassistantbackend.util.CookieUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletResponse response) {
        TokenResponse tokenResponse = authService.login(request);
        setTokenCookies(response, tokenResponse);
        return ApiResponse.success("登录成功", tokenResponse);
    }

    @PostMapping("/register")
    public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest request,
                                               HttpServletResponse response) {
        TokenResponse tokenResponse = authService.register(request);
        setTokenCookies(response, tokenResponse);
        return ApiResponse.success("注册成功", tokenResponse);
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refreshToken(HttpServletRequest request,
                                                   HttpServletResponse response) {
        String refreshToken = extractRefreshToken(request);
        TokenResponse tokenResponse = authService.refreshToken(refreshToken);
        setTokenCookies(response, tokenResponse);
        return ApiResponse.success("刷新成功", tokenResponse);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request,
                                   HttpServletResponse response) {
        String refreshToken = extractRefreshToken(request);
        authService.logout(refreshToken);
        CookieUtil.clearAllTokenCookies(response);
        return ApiResponse.success("登出成功", null);
    }

    /**
     * 提取 RefreshToken
     * 优先从 Cookie 获取，如果没有则从 Authorization 请求头获取
     */
    private String extractRefreshToken(HttpServletRequest request) {
        // 1. 优先从 Cookie 获取
        String refreshToken = CookieUtil.getCookieValue(request.getCookies(), "refresh_token");
        if (refreshToken != null && !refreshToken.isEmpty()) {
            return refreshToken;
        }

        // 2. 从 Authorization 请求头获取
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.replace("Bearer ", "");
        }

        return null;
    }

    /**
     * 设置 Token Cookie
     */
    private void setTokenCookies(HttpServletResponse response, TokenResponse tokenResponse) {
        CookieUtil.setAccessTokenCookie(response, tokenResponse.getAccessToken(), 3600);
        CookieUtil.setRefreshTokenCookie(response, tokenResponse.getRefreshToken(), 604800);
    }
}