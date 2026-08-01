package org.example.design.controller;

import org.example.design.entity.User;
import org.example.design.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 * 提供用户注册、登录、查询等接口
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserMapper userMapper;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> loginData) {
        Map<String, Object> response = new HashMap<>();

        try {
            String username = loginData.get("username");
            String password = loginData.get("password");

            if (username == null || password == null) {
                response.put("success", false);
                response.put("message", "用户名或密码不能为空");
                return ResponseEntity.badRequest().body(response);
            }

            User user = userMapper.findByUsername(username);

            if (user == null) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.ok(response);
            }

            // 检查用户是否被禁用
            if (user.getEnabled() == 0) {
                response.put("success", false);
                response.put("message", "账号已被禁用，请联系管理员");
                logger.warn("禁用用户尝试登录: {}", username);
                return ResponseEntity.ok(response);
            }

            // 【安全加固】检查用户是否被封禁
            if (user.getIsBanned() != null && user.getIsBanned() == 1) {
                response.put("success", false);
                response.put("message", "账号已被封禁，请联系管理员");
                logger.warn("被封禁用户尝试登录: {}", username);
                return ResponseEntity.ok(response);
            }

            if (!user.getPassword().equals(password)) {
                response.put("success", false);
                response.put("message", "密码错误");
                return ResponseEntity.ok(response);
            }

            // 登录成功
            response.put("success", true);
            response.put("message", "登录成功");
            response.put("userId", user.getId());
            response.put("username", user.getUsername());
            response.put("nickname", user.getNickname());
            response.put("role", user.getRole() != null ? user.getRole() : "user"); // 返回角色信息

            // 更新最后登录时间
            try {
                userMapper.updateLastLoginTime(username);
            } catch (Exception e) {
                logger.warn("更新最后登录时间失败: {}", e.getMessage());
            }

            logger.info("用户 {} 登录成功（角色: {}）", username, user.getRole());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("登录失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "系统错误");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody User user) {
        Map<String, Object> response = new HashMap<>();

        try {
            // 检查用户名是否已存在
            User existUser = userMapper.findByUsername(user.getUsername());
            if (existUser != null) {
                response.put("success", false);
                response.put("message", "用户名已存在");
                return ResponseEntity.ok(response);
            }

            // 插入新用户（默认角色为普通用户）
            user.setStatus(0);
            if (user.getRole() == null) user.setRole("user");
            if (user.getIsBanned() == null) user.setIsBanned(0);
            userMapper.insertUser(user);

            response.put("success", true);
            response.put("message", "注册成功");
            response.put("userId", user.getId());

            logger.info("新用户注册: {}", user.getUsername());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("注册失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "注册失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取所有在线用户
     */
    @GetMapping("/online")
    public ResponseEntity<Map<String, Object>> getOnlineUsers() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<User> onlineUsers = userMapper.findOnlineUsers();
            response.put("success", true);
            response.put("users", onlineUsers);
            response.put("count", onlineUsers.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取在线用户失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取在线用户失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取所有用户
     */
    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllUsers() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<User> users = userMapper.findAllUsers();
            response.put("success", true);
            response.put("users", users);
            response.put("count", users.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取所有用户失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取用户列表失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 根据用户名获取用户信息
     */
    @GetMapping("/{username}")
    public ResponseEntity<Map<String, Object>> getUserByUsername(@PathVariable String username) {
        Map<String, Object> response = new HashMap<>();

        try {
            User user = userMapper.findByUsername(username);

            if (user == null) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.ok(response);
            }

            response.put("success", true);
            response.put("user", user);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取用户信息失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取用户信息失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 禁用用户（管理员功能）
     */
    @PostMapping("/admin/disable/{userId}")
    public ResponseEntity<Map<String, Object>> disableUser(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        try {
            userMapper.updateEnabled(userId, 0);
            response.put("success", true);
            response.put("message", "用户已禁用");
            logger.info("管理员禁用用户ID: {}", userId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("禁用用户失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "禁用用户失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 启用用户（管理员功能）
     */
    @PostMapping("/admin/enable/{userId}")
    public ResponseEntity<Map<String, Object>> enableUser(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        try {
            userMapper.updateEnabled(userId, 1);
            response.put("success", true);
            response.put("message", "用户已启用");
            logger.info("管理员启用用户ID: {}", userId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("启用用户失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "启用用户失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取所有用户（管理员查看）
     */
    @GetMapping("/admin/users-list")
    public ResponseEntity<Map<String, Object>> getUsersList() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<User> users = userMapper.findAllUsers();
            response.put("success", true);
            response.put("users", users);
            response.put("total", users.size());
            response.put("enabledCount", users.stream().filter(u -> u.getEnabled() == 1).count());
            response.put("disabledCount", users.stream().filter(u -> u.getEnabled() == 0).count());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取用户列表失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取用户列表失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 系统监控：在线用户统计
     */
    @GetMapping("/admin/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<User> allUsers = userMapper.findAllUsers();
            List<User> onlineUsers = userMapper.findOnlineUsers();
            long enabledUsers = allUsers.stream().filter(u -> u.getEnabled() == 1).count();
            long disabledUsers = allUsers.stream().filter(u -> u.getEnabled() == 0).count();

            response.put("success", true);
            response.put("totalUsers", allUsers.size());
            response.put("onlineUsers", onlineUsers.size());
            response.put("enabledUsers", enabledUsers);
            response.put("disabledUsers", disabledUsers);
            response.put("timestamp", System.currentTimeMillis());

            logger.info("系统统计 - 总用户: {}, 在线: {}, 启用: {}, 禁用: {}",
                    allUsers.size(), onlineUsers.size(), enabledUsers, disabledUsers);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取统计信息失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取统计信息失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
