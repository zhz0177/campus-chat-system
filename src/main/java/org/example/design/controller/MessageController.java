package org.example.design.controller;

import org.example.design.entity.Message;
import org.example.design.mapper.MessageMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息控制器
 * 提供消息历史记录查询接口
 */
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private static final Logger logger = LoggerFactory.getLogger(MessageController.class);

    @Autowired
    private MessageMapper messageMapper;

    /**
     * 获取点对点聊天历史
     */
    @GetMapping("/history/{senderId}/{receiverId}")
    public ResponseEntity<Map<String, Object>> getMessageHistory(
            @PathVariable Long senderId,
            @PathVariable Long receiverId) {

        Map<String, Object> response = new HashMap<>();

        try {
            List<Message> messages = messageMapper.getMessageHistory(senderId, receiverId);
            response.put("success", true);
            response.put("messages", messages);
            response.put("count", messages.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取聊天历史失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取聊天历史失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取群聊消息历史
     */
    @GetMapping("/group")
    public ResponseEntity<Map<String, Object>> getGroupMessages(
            @RequestParam(defaultValue = "50") Integer limit) {

        Map<String, Object> response = new HashMap<>();

        try {
            List<Message> messages = messageMapper.getGroupMessages(limit);
            response.put("success", true);
            response.put("messages", messages);
            response.put("count", messages.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取群聊历史失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取群聊历史失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取用户所有相关消息
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserMessages(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<Message> messages = messageMapper.getMessagesByUserId(userId);
            response.put("success", true);
            response.put("messages", messages);
            response.put("count", messages.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取用户消息失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取用户消息失败");
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
