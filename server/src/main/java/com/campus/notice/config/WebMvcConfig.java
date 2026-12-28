package com.campus.notice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 拦截器配置
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",           // 统一账号密码登录
                        "/api/auth/schools",         // 公开已入驻学校列表 (用于登录选择)
                        "/api/auth/teacher/login",   // 微信小程序免密/手机号登录
                        "/api/auth/teacher/register",// 个人教师自助体验注册
                        "/api/device/**",            // 大屏终端接口
                        "/error"                     // 默认错误处理
                );
    }
}
