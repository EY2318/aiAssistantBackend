package asia.lynne.aiassistantbackend.config;

import asia.lynne.aiassistantbackend.interceptor.SessionIdValidationInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 * 配置拦截器
 *
 * @author LingLed
 * @version 1.0
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private SessionIdValidationInterceptor sessionIdValidationInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 SessionId 校验拦截器
        registry.addInterceptor(sessionIdValidationInterceptor)
                .addPathPatterns("/api/chat/stream/**", "/api/chat/sessions/**")
                .excludePathPatterns("/api/chat/stream", "/api/chat/sessions");
    }
}
