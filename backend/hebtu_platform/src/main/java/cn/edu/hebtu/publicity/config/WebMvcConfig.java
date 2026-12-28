package cn.edu.hebtu.publicity.config;

import cn.edu.hebtu.publicity.interceptor.UserContextInterceptor;
import cn.edu.hebtu.publicity.interceptor.OperationLogInterceptor;
import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 全局配置。
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final UserContextInterceptor userContextInterceptor;

    private final OperationLogInterceptor operationLogInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(userContextInterceptor)
            .addPathPatterns("/admin/**", "/user/**", "/mini/**")
            .excludePathPatterns(
                "/admin/auth/login",
                "/user/auth/login",
                "/mini/auth/wechat-login",
                "/mini/auth/wechat-bind",
                "/mini/auth/wechat-register",
                "/mini/auth/bind-scan",
                "/mini/teams/options",
                "/mini/auth/phone-login",
                "/user/wechat/bind-stream",
                "/user/mini/bind-stream"
            );
        registry.addInterceptor(operationLogInterceptor)
            .addPathPatterns("/admin/**", "/user/teacher/students", "/user/teacher/students/**")
            .excludePathPatterns("/admin/auth/login");
    }

    @Override

    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/UEditor/**").addResourceLocations("classpath:/UEditor/utf8-jsp/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
            .allowedOriginPatterns(
                        "https://sxzjxc.hebtu.edu.cn",
                "http://localhost:*",
                "http://127.0.0.1:*",
                "http://192.168.*:*",
                "http://10.*:*",
                "http://172.16.*:*",
                "http://172.17.*:*",
                "http://172.18.*:*",
                "http://172.19.*:*",
                "http://172.20.*:*",
                "http://172.21.*:*",
                "http://172.22.*:*",
                "http://172.23.*:*",
                "http://172.24.*:*",
                "http://172.25.*:*",
                "http://172.26.*:*",
                "http://172.27.*:*",
                "http://172.28.*:*",
                "http://172.29.*:*",
                "http://172.30.*:*",
                "http://172.31.*:*",
                "http://110.42.192.178",
                "https://110.42.192.178"
            )
            .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .exposedHeaders("Authorization")
            .allowCredentials(true)
            .maxAge(3600);
    }
}
