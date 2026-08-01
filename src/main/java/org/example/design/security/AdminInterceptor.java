package org.example.design.security;

import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.design.entity.User;
import org.example.design.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理员权限拦截器
 * 所有 /api/admin/** 路由必须验证 role 为 'admin'
 */
@Component
public class AdminInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(AdminInterceptor.class);
    private static final Gson gson = new Gson();

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从请求头获取管理员用户名
        String adminUsername = request.getHeader("X-Admin-User");

        if (adminUsername == null || adminUsername.isEmpty()) {
            logger.warn("管理员接口访问被拒绝：缺少 X-Admin-User 请求头");
            sendError(response, 401, "未授权：缺少管理员身份标识");
            return false;
        }

        // 查询用户信息并验证角色
        try {
            User user = userMapper.findByUsername(adminUsername);

            if (user == null) {
                logger.warn("管理员接口访问被拒绝：用户 {} 不存在", adminUsername);
                sendError(response, 403, "用户不存在");
                return false;
            }

            if (!"admin".equals(user.getRole())) {
                logger.warn("越权访问！用户 {} (role={}) 尝试访问管理员接口: {}",
                        adminUsername, user.getRole(), request.getRequestURI());
                sendError(response, 403, "权限不足：需要管理员权限");
                return false;
            }

            if (user.getIsBanned() != null && user.getIsBanned() == 1) {
                logger.warn("被封禁用户 {} 尝试访问管理员接口", adminUsername);
                sendError(response, 403, "账号已被封禁");
                return false;
            }

            // 验证通过，将管理员信息存入 request 属性
            request.setAttribute("adminUser", user);
            logger.info("管理员 {} 访问: {}", adminUsername, request.getRequestURI());
            return true;

        } catch (Exception e) {
            logger.error("管理员权限验证异常: {}", e.getMessage());
            sendError(response, 500, "服务器内部错误");
            return false;
        }
    }

    /**
     * 返回 JSON 错误响应
     */
    private void sendError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("message", message);

        response.getWriter().write(gson.toJson(errorResponse));
    }
}
