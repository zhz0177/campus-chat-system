package org.example.design.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.design.entity.User;
import org.example.design.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理页面访问拦截器
 * 阻止非管理员用户访问 /admin.html
 */
@Component
public class AdminPageInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(AdminPageInterceptor.class);

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 从 Cookie 中获取当前登录用户名
        String username = getCookieValue(request, "chat_username");

        if (username == null || username.isEmpty()) {
            logger.warn("未登录用户尝试访问管理页面，跳转登录");
            response.sendRedirect("/?error=need_login");
            return false;
        }

        try {
            User user = userMapper.findByUsername(username);
            if (user == null || !"admin".equals(user.getRole())) {
                logger.warn("非管理员用户 {} 尝试访问管理页面，已拦截", username);
                response.sendRedirect("/?error=need_admin");
                return false;
            }

            logger.info("管理员 {} 访问管理页面", username);
            return true;
        } catch (Exception e) {
            logger.error("管理页面权限验证异常: {}", e.getMessage());
            response.sendRedirect("/?error=server_error");
            return false;
        }
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
