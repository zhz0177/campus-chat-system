package org.example.design.config;

import org.example.design.security.AdminInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置类 - 处理跨域
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private AdminInterceptor adminInterceptor;

    @Autowired
    private org.example.design.security.AdminPageInterceptor adminPageInterceptor;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 拦截管理员 API 接口
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/admin/**", "/api/user/admin/**")
                .excludePathPatterns("/api/user/login", "/api/user/register", "/api/user/online", "/api/user/all", "/api/user/{username}");

        // 拦截管理页面访问（非管理员无法访问 admin.html）
        registry.addInterceptor(adminPageInterceptor)
                .addPathPatterns("/admin.html");
    }
}
