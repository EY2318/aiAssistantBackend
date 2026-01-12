package asia.lynne.aiassistantbackend.config;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Spring Security 上下文配置
 * 配置 SecurityContext 使用 MODE_INHERITABLETHREADLOCAL
 * 这样 SecurityContext 会自动传播到子线程
 * 解决 SSE 流式响应中 SecurityContext 丢失的问题
 *
 * @author LingLed
 * @version 1.0
 */
@Component
public class SecurityContextHolderConfig {

    @PostConstruct
    public void configureSecurityContextHolder() {
        SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
    }
}