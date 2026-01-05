package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.dto.LoginRequest;
import asia.lynne.aiassistantbackend.dto.RegisterRequest;
import asia.lynne.aiassistantbackend.dto.TokenResponse;
import asia.lynne.aiassistantbackend.service.AuthService;
import asia.lynne.aiassistantbackend.util.CookieUtil;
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
    public ApiResponse<TokenResponse> refreshToken(@RequestHeader("Authorization") String authHeader,
                                                   HttpServletResponse response) {
        String refreshToken = authHeader.replace("Bearer ", "");
        TokenResponse tokenResponse = authService.refreshToken(refreshToken);
        setTokenCookies(response, tokenResponse);
        return ApiResponse.success("刷新成功", tokenResponse);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String authHeader,
                                   HttpServletResponse response) {
        String refreshToken = authHeader.replace("Bearer ", "");
        authService.logout(refreshToken);
        CookieUtil.clearAllTokenCookies(response);
        return ApiResponse.success("登出成功", null);
    }

    /**
     * 设置 Token Cookie
     */
    private void setTokenCookies(HttpServletResponse response, TokenResponse tokenResponse) {
        CookieUtil.setAccessTokenCookie(response, tokenResponse.getAccessToken(), 3600);
        CookieUtil.setRefreshTokenCookie(response, tokenResponse.getRefreshToken(), 604800);
    }
}