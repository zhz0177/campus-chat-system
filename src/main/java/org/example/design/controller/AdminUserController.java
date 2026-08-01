package org.example.design.controller;

import com.google.gson.Gson;
import org.example.design.entity.AdminAuditLog;
import org.example.design.entity.SensitiveWord;
import org.example.design.entity.User;
import org.example.design.mapper.AdminAuditLogMapper;
import org.example.design.mapper.SensitiveWordMapper;
import org.example.design.mapper.UserMapper;
import org.example.design.security.SensitiveWordFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 管理员专用控制器
 * 所有接口需通过 AdminInterceptor 权限校验
 */
@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    private static final Logger logger = LoggerFactory.getLogger(AdminUserController.class);
    private static final Gson gson = new Gson();

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdminAuditLogMapper auditLogMapper;

    @Autowired
    private SensitiveWordMapper sensitiveWordMapper;

    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;

    // ==================== 用户管理 ====================

    /**
     * 分页查看所有用户列表
     */
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        Map<String, Object> response = new HashMap<>();
        try {
            int offset = (page - 1) * size;
            List<User> users = userMapper.findAllUsersPaged(offset, size);
            int total = userMapper.countUsers();

            // 清除密码字段
            users.forEach(u -> u.setPassword(null));

            response.put("success", true);
            response.put("users", users);
            response.put("total", total);
            response.put("page", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取用户列表失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "获取用户列表失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 封禁/解封用户
     */
    @PostMapping("/ban")
    public ResponseEntity<Map<String, Object>> banUser(
            @RequestBody Map<String, Object> body,
            @RequestAttribute("adminUser") User adminUser) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long userId = Long.valueOf(body.get("userId").toString());
            int banStatus = Integer.parseInt(body.get("isBanned").toString()); // 0=解封, 1=封禁
            String reason = body.getOrDefault("reason", "").toString();

            User targetUser = userMapper.findById(userId);
            if (targetUser == null) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.ok(response);
            }

            // 防止管理员封禁自己
            if (targetUser.getUsername().equals(adminUser.getUsername())) {
                response.put("success", false);
                response.put("message", "不能封禁自己");
                return ResponseEntity.ok(response);
            }

            userMapper.updateBanned(userId, banStatus);

            // 写入审计日志
            AdminAuditLog auditLog = new AdminAuditLog();
            auditLog.setAdminUsername(adminUser.getUsername());
            auditLog.setAction(banStatus == 1 ? "BAN" : "UNBAN");
            auditLog.setTargetUser(targetUser.getUsername());
            auditLog.setDetails(banStatus == 1 ? "封禁原因: " + reason : "解封用户");
            auditLog.setCreatedAt(new Date());
            auditLogMapper.insertLog(auditLog);

            String action = banStatus == 1 ? "封禁" : "解封";
            logger.info("管理员 {} {}了用户 {}", adminUser.getUsername(), action, targetUser.getUsername());

            response.put("success", true);
            response.put("message", "用户已" + action);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("封禁操作失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "操作失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // ==================== 审计日志 ====================

    /**
     * 查看审计日志
     */
    @GetMapping("/audit-logs")
    public ResponseEntity<Map<String, Object>> getAuditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        Map<String, Object> response = new HashMap<>();
        try {
            int offset = (page - 1) * size;
            List<AdminAuditLog> logs = auditLogMapper.findLogs(offset, size);
            int total = auditLogMapper.countLogs();

            response.put("success", true);
            response.put("logs", logs);
            response.put("total", total);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取审计日志失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "获取审计日志失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // ==================== 敏感词管理 ====================

    /**
     * 查看敏感词列表
     */
    @GetMapping("/sensitive-words")
    public ResponseEntity<Map<String, Object>> getSensitiveWords() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<SensitiveWord> words = sensitiveWordMapper.findAll();
            response.put("success", true);
            response.put("words", words);
            response.put("count", words.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取敏感词列表失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "获取敏感词列表失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 添加敏感词
     */
    @PostMapping("/sensitive-words")
    public ResponseEntity<Map<String, Object>> addSensitiveWord(
            @RequestBody Map<String, Object> body,
            @RequestAttribute("adminUser") User adminUser) {
        Map<String, Object> response = new HashMap<>();
        try {
            String word = body.get("word").toString().trim();
            int level = Integer.parseInt(body.getOrDefault("level", "1").toString());

            if (word.isEmpty()) {
                response.put("success", false);
                response.put("message", "敏感词不能为空");
                return ResponseEntity.ok(response);
            }

            SensitiveWord sw = new SensitiveWord();
            sw.setWord(word);
            sw.setLevel(level);
            sw.setEnabled(1);
            sw.setCreatedAt(new Date());
            sensitiveWordMapper.insertWord(sw);

            // 热更新敏感词过滤器
            sensitiveWordFilter.reloadSensitiveWords();

            // 审计日志
            AdminAuditLog auditLog = new AdminAuditLog();
            auditLog.setAdminUsername(adminUser.getUsername());
            auditLog.setAction("ADD_SENSITIVE_WORD");
            auditLog.setTargetUser("-");
            auditLog.setDetails("添加敏感词: " + word + " (等级: " + level + ")");
            auditLog.setCreatedAt(new Date());
            auditLogMapper.insertLog(auditLog);

            response.put("success", true);
            response.put("message", "敏感词已添加");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("添加敏感词失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "添加失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 删除敏感词
     */
    @DeleteMapping("/sensitive-words/{id}")
    public ResponseEntity<Map<String, Object>> deleteSensitiveWord(
            @PathVariable Long id,
            @RequestAttribute("adminUser") User adminUser) {
        Map<String, Object> response = new HashMap<>();
        try {
            sensitiveWordMapper.deleteById(id);
            sensitiveWordFilter.reloadSensitiveWords();

            AdminAuditLog auditLog = new AdminAuditLog();
            auditLog.setAdminUsername(adminUser.getUsername());
            auditLog.setAction("DELETE_SENSITIVE_WORD");
            auditLog.setTargetUser("-");
            auditLog.setDetails("删除敏感词ID: " + id);
            auditLog.setCreatedAt(new Date());
            auditLogMapper.insertLog(auditLog);

            response.put("success", true);
            response.put("message", "敏感词已删除");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("删除敏感词失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "删除失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // ==================== 统计面板 ====================

    /**
     * 管理面板统计信息
     */
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<User> allUsers = userMapper.findAllUsers();
            int totalUsers = allUsers.size();
            long onlineCount = allUsers.stream().filter(u -> u.getStatus() == 1).count();
            long bannedCount = allUsers.stream().filter(u -> u.getIsBanned() != null && u.getIsBanned() == 1).count();
            long enabledCount = allUsers.stream().filter(u -> u.getEnabled() == 1).count();
            int sensitiveWordCount = sensitiveWordMapper.findAll().size();
            int auditLogCount = auditLogMapper.countLogs();

            response.put("success", true);
            response.put("totalUsers", totalUsers);
            response.put("onlineUsers", onlineCount);
            response.put("bannedUsers", bannedCount);
            response.put("enabledUsers", enabledCount);
            response.put("sensitiveWords", sensitiveWordCount);
            response.put("auditLogs", auditLogCount);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取仪表盘数据失败: {}", e.getMessage());
            response.put("success", false);
            response.put("message", "获取数据失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
