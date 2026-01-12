package asia.lynne.aiassistantbackend.config;

import asia.lynne.aiassistantbackend.interceptor.SessionIdValidationInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.ser.PropertyFilter;
import com.fasterxml.jackson.databind.ser.impl.SimpleBeanPropertyFilter;
import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import dev.langchain4j.model.output.TokenUsage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.List;

/**
 * Web MVC 配置
 * 配置拦截器和 Jackson 序列化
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
                .addPathPatterns("/api/api/chat/stream/**", "/api/api/chat/sessions/**")  // 兼容前端重复添加 /api 前缀
                .excludePathPatterns("/api/chat/stream", "/api/chat/sessions")
                .excludePathPatterns("/api/api/chat/stream", "/api/api/chat/sessions");  // 兼容前端重复添加 /api 前缀
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter jacksonConverter) {
                ObjectMapper objectMapper = jacksonConverter.getObjectMapper();
                // 忽略无法序列化的属性,而不是抛出异常
                objectMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
                // 配置忽略未知属性
                objectMapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            }
        }
    }
}
