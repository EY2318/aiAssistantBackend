package asia.lynne.aiassistantbackend.service;

import asia.lynne.aiassistantbackend.dto.LoginRequest;
import asia.lynne.aiassistantbackend.dto.RegisterRequest;
import asia.lynne.aiassistantbackend.dto.TokenResponse;
import asia.lynne.aiassistantbackend.entity.User;
import asia.lynne.aiassistantbackend.exception.BusinessException;
import asia.lynne.aiassistantbackend.exception.ErrorCode;
import asia.lynne.aiassistantbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final JwtUtil jwtUtil;

    @Value("${jwt.access-token-expiration:3600000}")
    private Long accessTokenExpiration;

    @Value("${jwt.refresh-token-expiration:604800000}")
    private Long refreshTokenExpiration;

    public TokenResponse login(LoginRequest request) {
        User user = userService.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!userService.checkPassword(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        saveRefreshToken(user.getId(), refreshToken);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(accessTokenExpiration / 1000)
                .build();
    }

    public TokenResponse register(RegisterRequest request) {
        User user = userService.register(request);
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        saveRefreshToken(user.getId(), refreshToken);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(accessTokenExpiration / 1000)
                .build();
    }

    public TokenResponse refreshToken(String refreshToken) {
        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID);
        }

        if (!refreshTokenService.exists(refreshToken)) {
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        Long userId = jwtUtil.extractUserId(refreshToken);
        User user = userService.findById(userId);

        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        String newAccessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getId());

        deleteRefreshToken(refreshToken);
        saveRefreshToken(user.getId(), newRefreshToken);

        return TokenResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(accessTokenExpiration / 1000)
                .build();
    }

    public void logout(String refreshToken) {
        deleteRefreshToken(refreshToken);
    }

    private void saveRefreshToken(Long userId, String token) {
        refreshTokenService.deleteAllUserTokens(userId);
        refreshTokenService.saveRefreshToken(userId, token, Duration.ofMillis(refreshTokenExpiration));
    }

    private void deleteRefreshToken(String token) {
        refreshTokenService.deleteToken(token);
    }
}