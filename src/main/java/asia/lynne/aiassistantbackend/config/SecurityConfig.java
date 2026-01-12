package asia.lynne.aiassistantbackend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // 认证接口放行
                .requestMatchers("/api/auth/**").permitAll()
                // SSE 流式接口放行（由 Controller 中的 @PreAuthorize 控制）
                .requestMatchers("/api/chat/stream/**").permitAll()
                .requestMatchers("/api/chat/cancel/**").permitAll()
                // 聊天接口需要认证（通过 @PreAuthorize 控制具体权限）
                .requestMatchers("/api/chat/**").authenticated()
                // 文档管理接口需要认证（具体权限由 Controller 中的 @PreAuthorize 控制）
                .requestMatchers("/api/documents/**").authenticated()
                // 兼容前端重复添加 /api 前缀的情况
                .requestMatchers("/api/api/auth/**").permitAll()
                .requestMatchers("/api/api/chat/stream/**").permitAll()
                .requestMatchers("/api/api/chat/cancel/**").permitAll()
                .requestMatchers("/api/api/chat/**").authenticated()
                .requestMatchers("/api/api/documents/**").authenticated()
                // 静态资源放行
                .requestMatchers("/js/**", "/css/**", "/images/**", "/favicon.ico").permitAll()
                // 错误页面放行
                .requestMatchers("/error").permitAll()
                // 其他所有请求需要认证
                .anyRequest().authenticated()
            )
            // 添加 JWT 认证过滤器
            .addFilterBefore(jwtAuthenticationFilter, org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}