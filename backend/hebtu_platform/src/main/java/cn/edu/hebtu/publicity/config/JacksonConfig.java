package cn.edu.hebtu.publicity.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.PropertyNamingStrategies;

/**
 * Jackson 全局序列化配置。
 *
 * <p>Spring Boot 4 使用 Jackson 3，统一在 JsonMapper Builder 上设置 snake_case，
 * 保证对外 JSON 字段和 Apifox 契约一致。</p>
 */
@Configuration
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer jsonMapperBuilderCustomizer() {
        return builder -> builder.propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
    }
}
