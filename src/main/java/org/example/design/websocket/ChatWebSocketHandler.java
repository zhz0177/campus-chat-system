package org.example.design.websocket;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import org.example.design.dto.ChatMessage;
import org.example.design.entity.Message;
import org.example.design.entity.User;
import org.example.design.mapper.MessageMapper;
import org.example.design.mapper.UserMapper;
import org.example.design.security.SensitiveWordFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 聊天处理器（安全加固版 v2）
 * 支持：管理员踢人、禁言、系统公告、敏感词过滤
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private static final Gson gson = new Gson();

    // 安全配置常量
    private static final int MAX_MESSAGE_SIZE = 10240;
    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MAX_CONTENT_LENGTH = 5000;

    // 客服账号（始终在线）
    private static final String SERVICE_ACCOUNT = "customer_service";
    private static final String SERVICE_ACCOUNT_DISPLAY = "💼 客服";

    // 线程安全的在线用户列表：key=username, value=WebSocketSession
    private static final ConcurrentHashMap<String, WebSocketSession> onlineUsers = new ConcurrentHashMap<>();

    // 用户名与Session的映射：key=sessionId, value=username
    private static final ConcurrentHashMap<String, String> sessionUserMap = new ConcurrentHashMap<>();

    // 用户角色缓存：key=username, value=role
    private static final ConcurrentHashMap<String, String> userRoleMap = new ConcurrentHashMap<>();

    // 临时禁言名单：key=username, value=解禁时间戳
    private static final ConcurrentHashMap<String, Long> mutedUsers = new ConcurrentHashMap<>();

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;

    /**
     * 连接建立后调用
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("新的 WebSocket 连接建立，Session ID: {}", session.getId());

        String username = extractUsername(session);

        // 安全验证：用户名有效性检查
        if (username == null || username.isEmpty()) {
            logger.warn("WebSocket 连接缺少用户名参数，拒绝连接");
            session.close(CloseStatus.BAD_DATA.withReason("Missing username"));
            return;
        }

        if (username.length() > MAX_USERNAME_LENGTH) {
            session.close(CloseStatus.BAD_DATA.withReason("Username too long"));
            return;
        }

        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            session.close(CloseStatus.BAD_DATA.withReason("Invalid username format"));
            return;
        }

        // 检查用户是否存在及状态
        try {
            User user = userMapper.findByUsername(username);
            if (user == null) {
                logger.warn("用户 {} 不存在于数据库，拒绝连接", username);
                session.close(CloseStatus.BAD_DATA.withReason("User not found"));
                return;
            }

            // 【安全加固】检查是否被封禁
            if (user.getIsBanned() != null && user.getIsBanned() == 1) {
                logger.warn("被封禁用户 {} 尝试连接，已拒绝", username);
                session.close(CloseStatus.POLICY_VIOLATION.withReason("Account banned"));
                return;
            }

            // 缓存用户角色
            userRoleMap.put(username, user.getRole() != null ? user.getRole() : "user");

        } catch (Exception e) {
            logger.error("验证用户 {} 时数据库查询失败: {}", username, e.getMessage());
            session.close(CloseStatus.SERVER_ERROR.withReason("Database error"));
            return;
        }

        // 将用户加入在线列表
        onlineUsers.put(username, session);
        sessionUserMap.put(session.getId(), username);

        // 更新数据库中的用户在线状态 + 最后登录时间
        try {
            userMapper.updateStatus(username, 1);
            userMapper.updateLastLoginTime(username);
        } catch (Exception e) {
            logger.error("更新用户 {} 状态失败: {}", username, e.getMessage());
        }

        logger.info("用户 {} 上线（角色: {}），当前在线人数: {}", username, userRoleMap.get(username), onlineUsers.size());

        // 广播最新的在线用户列表给所有人
        broadcastOnlineUsers();
    }

    /**
     * 处理接收到的文本消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();

        if (payload.length() > MAX_MESSAGE_SIZE) {
            sendErrorMessage(session, "消息长度超过限制");
            return;
        }

        try {
            ChatMessage chatMessage;
            try {
                chatMessage = gson.fromJson(payload, ChatMessage.class);
            } catch (JsonSyntaxException e) {
                sendErrorMessage(session, "消息格式错误");
                return;
            }

            if (chatMessage == null || chatMessage.getType() == null) {
                sendErrorMessage(session, "消息字段不完整");
                return;
            }

            String sessionUsername = sessionUserMap.get(session.getId());
            String messageType = chatMessage.getType();

            // ========== 管理员控制指令处理 ==========
            if ("ADMIN_KICK".equals(messageType)) {
                handleAdminKick(session, sessionUsername, chatMessage);
                return;
            }
            if ("ADMIN_MUTE".equals(messageType)) {
                handleAdminMute(session, sessionUsername, chatMessage);
                return;
            }
            if ("SYSTEM_ANNOUNCEMENT".equals(messageType)) {
                handleSystemAnnouncement(session, sessionUsername, chatMessage);
                return;
            }
            if ("MASS_MSG".equals(messageType)) {
                handleMassMessage(session, sessionUsername, chatMessage);
                return;
            }

            // ========== 普通消息处理 ==========

            // 身份验证
            if (chatMessage.getSenderUsername() == null || chatMessage.getContent() == null) {
                sendErrorMessage(session, "消息字段不完整");
                return;
            }

            if (!chatMessage.getSenderUsername().equals(sessionUsername)) {
                logger.warn("用户 {} 尝试伪造发送者身份为: {}", sessionUsername, chatMessage.getSenderUsername());
                sendErrorMessage(session, "身份验证失败");
                return;
            }

            // 【安全加固】检查是否被禁言
            if (isMuted(sessionUsername)) {
                sendErrorMessage(session, "你已被禁言，无法发送消息");
                return;
            }

            if (chatMessage.getContent().length() > MAX_CONTENT_LENGTH) {
                sendErrorMessage(session, "消息内容过长");
                return;
            }

            // 【安全加固】敏感词过滤
            String originalContent = chatMessage.getContent();
            String filteredContent = sensitiveWordFilter.filter(originalContent);
            if (!filteredContent.equals(originalContent)) {
                logger.warn("[敏感词] 用户 {} 的消息包含敏感词，已过滤。原文: \"{}\" → 过滤后: \"{}\"",
                        sessionUsername, originalContent, filteredContent);
                chatMessage.setContent(filteredContent);
            }

            chatMessage.setTimestamp(System.currentTimeMillis());

            switch (messageType) {
                case "P2P":
                    handleP2PMessage(chatMessage);
                    break;
                case "GROUP":
                    handleGroupMessage(chatMessage);
                    break;
                case "LOGIN":
                    logger.info("用户 {} 登录", sessionUsername);
                    break;
                default:
                    sendErrorMessage(session, "未知的消息类型");
            }

        } catch (Exception e) {
            logger.error("处理消息时发生错误: {}", e.getMessage(), e);
            sendErrorMessage(session, "服务器处理错误");
        }
    }

    // ==================== 管理员控制指令 ====================

    /**
     * 处理管理员踢人指令
     */
    private void handleAdminKick(WebSocketSession session, String adminUsername, ChatMessage msg) {
        if (!isAdmin(adminUsername)) {
            sendErrorMessage(session, "权限不足：需要管理员权限");
            return;
        }

        String targetUsername = msg.getTarget();
        if (targetUsername == null || targetUsername.isEmpty()) {
            sendErrorMessage(session, "目标用户不能为空");
            return;
        }

        // 不能踢自己
        if (targetUsername.equals(adminUsername)) {
            sendErrorMessage(session, "不能踢出自己");
            return;
        }

        WebSocketSession targetSession = onlineUsers.get(targetUsername);
        if (targetSession == null || !targetSession.isOpen()) {
            sendErrorMessage(session, "用户 " + targetUsername + " 不在线");
            return;
        }

        try {
            // 向被踢用户发送通知
            ChatMessage kickNotice = new ChatMessage();
            kickNotice.setType("KICKED");
            kickNotice.setContent("你已被管理员踢出聊天室");
            kickNotice.setTimestamp(System.currentTimeMillis());
            targetSession.sendMessage(new TextMessage(gson.toJson(kickNotice)));

            // 关闭被踢用户的连接
            targetSession.close(CloseStatus.NORMAL.withReason("Kicked by admin"));

            logger.info("管理员 {} 踢出了用户 {}", adminUsername, targetUsername);

            // 向管理员发送成功反馈
            ChatMessage feedback = new ChatMessage();
            feedback.setType("ADMIN_RESULT");
            feedback.setContent("已成功踢出用户: " + targetUsername);
            feedback.setTimestamp(System.currentTimeMillis());
            session.sendMessage(new TextMessage(gson.toJson(feedback)));

        } catch (Exception e) {
            logger.error("踢人操作失败: {}", e.getMessage());
            sendErrorMessage(session, "踢人操作失败");
        }
    }

    /**
     * 处理管理员禁言指令
     */
    private void handleAdminMute(WebSocketSession session, String adminUsername, ChatMessage msg) {
        if (!isAdmin(adminUsername)) {
            sendErrorMessage(session, "权限不足：需要管理员权限");
            return;
        }

        String targetUsername = msg.getTarget();
        Integer duration = msg.getDuration(); // 秒数

        if (targetUsername == null || targetUsername.isEmpty()) {
            sendErrorMessage(session, "目标用户不能为空");
            return;
        }

        if (duration == null || duration <= 0) {
            duration = 300; // 默认5分钟
        }

        long unmuteTime = System.currentTimeMillis() + (duration * 1000L);
        mutedUsers.put(targetUsername, unmuteTime);

        logger.info("管理员 {} 禁言了用户 {}，持续 {} 秒", adminUsername, targetUsername, duration);

        // 通知被禁言用户
        WebSocketSession targetSession = onlineUsers.get(targetUsername);
        if (targetSession != null && targetSession.isOpen()) {
            try {
                ChatMessage muteNotice = new ChatMessage();
                muteNotice.setType("MUTED");
                muteNotice.setContent("你已被管理员禁言 " + duration + " 秒");
                muteNotice.setTimestamp(System.currentTimeMillis());
                targetSession.sendMessage(new TextMessage(gson.toJson(muteNotice)));
            } catch (Exception e) {
                logger.error("通知禁言用户失败: {}", e.getMessage());
            }
        }

        // 向管理员发送成功反馈
        try {
            ChatMessage feedback = new ChatMessage();
            feedback.setType("ADMIN_RESULT");
            feedback.setContent("已禁言用户 " + targetUsername + "，持续 " + duration + " 秒");
            feedback.setTimestamp(System.currentTimeMillis());
            session.sendMessage(new TextMessage(gson.toJson(feedback)));
        } catch (Exception e) {
            logger.error("发送管理员反馈失败: {}", e.getMessage());
        }
    }

    /**
     * 处理系统公告广播
     */
    private void handleSystemAnnouncement(WebSocketSession session, String adminUsername, ChatMessage msg) {
        if (!isAdmin(adminUsername)) {
            sendErrorMessage(session, "权限不足：需要管理员权限");
            return;
        }

        String content = msg.getContent();
        if (content == null || content.trim().isEmpty()) {
            sendErrorMessage(session, "公告内容不能为空");
            return;
        }

        // 敏感词过滤（公告也需过滤）
        content = sensitiveWordFilter.filter(content);

        logger.info("管理员 {} 发布系统公告: {}", adminUsername, content);

        // 封装为 ANNOUNCEMENT 消息群发
        ChatMessage announcement = new ChatMessage();
        announcement.setType("ANNOUNCEMENT");
        announcement.setContent(content);
        announcement.setSenderUsername("系统公告");
        announcement.setTimestamp(System.currentTimeMillis());

        String jsonMessage = gson.toJson(announcement);

        onlineUsers.forEach((username, userSession) -> {
            if (userSession.isOpen()) {
                try {
                    userSession.sendMessage(new TextMessage(jsonMessage));
                } catch (Exception e) {
                    logger.error("广播公告给 {} 失败: {}", username, e.getMessage());
                }
            }
        });

        // 向管理员发送成功反馈
        try {
            ChatMessage feedback = new ChatMessage();
            feedback.setType("ADMIN_RESULT");
            feedback.setContent("公告已发送给 " + onlineUsers.size() + " 个在线用户");
            feedback.setTimestamp(System.currentTimeMillis());
            session.sendMessage(new TextMessage(gson.toJson(feedback)));
        } catch (Exception e) {
            logger.error("发送管理员反馈失败: {}", e.getMessage());
        }
    }

    // ==================== 普通消息处理 ====================

    /**
     * 处理批量私聊群发消息
     */
    private void handleMassMessage(WebSocketSession session, String sessionUsername, ChatMessage msg) {
        // 身份验证
        if (msg.getSenderUsername() == null || !msg.getSenderUsername().equals(sessionUsername)) {
            sendErrorMessage(session, "身份验证失败");
            return;
        }

        // 检查禁言
        if (isMuted(sessionUsername)) {
            sendErrorMessage(session, "你已被禁言，无法发送消息");
            return;
        }

        List<String> toUsers = msg.getToUsers();
        if (toUsers == null || toUsers.isEmpty()) {
            sendErrorMessage(session, "群发目标用户列表不能为空");
            return;
        }

        String content = msg.getContent();
        if (content == null || content.trim().isEmpty()) {
            sendErrorMessage(session, "消息内容不能为空");
            return;
        }

        if (content.length() > MAX_CONTENT_LENGTH) {
            sendErrorMessage(session, "消息内容过长");
            return;
        }

        // 敏感词过滤
        String filteredContent = sensitiveWordFilter.filter(content);
        long timestamp = System.currentTimeMillis();

        int successCount = 0;
        List<String> failedUsers = new ArrayList<>();

        for (String targetUsername : toUsers) {
            WebSocketSession targetSession = onlineUsers.get(targetUsername);
            if (targetSession != null && targetSession.isOpen()) {
                try {
                    ChatMessage p2pMsg = new ChatMessage();
                    p2pMsg.setType("P2P");
                    p2pMsg.setSenderUsername(sessionUsername);
                    p2pMsg.setReceiverUsername(targetUsername);
                    p2pMsg.setContent(filteredContent);
                    p2pMsg.setTimestamp(timestamp);

                    targetSession.sendMessage(new TextMessage(gson.toJson(p2pMsg)));
                    successCount++;

                    // 保存到数据库
                    saveMessageToDatabase(p2pMsg);
                } catch (Exception e) {
                    logger.error("群发消息给 {} 失败: {}", targetUsername, e.getMessage());
                    failedUsers.add(targetUsername);
                }
            } else {
                failedUsers.add(targetUsername);
            }
        }

        // 向发送者回发消息（让其聊天窗口也能显示）
        try {
            ChatMessage echoMsg = new ChatMessage();
            echoMsg.setType("P2P");
            echoMsg.setSenderUsername(sessionUsername);
            echoMsg.setReceiverUsername(toUsers.get(0));
            echoMsg.setContent(filteredContent);
            echoMsg.setTimestamp(timestamp);
            session.sendMessage(new TextMessage(gson.toJson(echoMsg)));
        } catch (Exception e) {
            logger.error("回发群发消息给发送者失败: {}", e.getMessage());
        }

        // 向发送者发送群发结果反馈
        try {
            ChatMessage feedback = new ChatMessage();
            feedback.setType("ADMIN_RESULT");
            if (failedUsers.isEmpty()) {
                feedback.setContent("群发成功：已发送给 " + successCount + " 个用户");
            } else {
                feedback.setContent("群发完成：成功 " + successCount + " 人，失败 " + failedUsers.size() + " 人（" + String.join(", ", failedUsers) + "）");
            }
            feedback.setTimestamp(System.currentTimeMillis());
            session.sendMessage(new TextMessage(gson.toJson(feedback)));
        } catch (Exception e) {
            logger.error("发送群发反馈失败: {}", e.getMessage());
        }

        logger.info("用户 {} 群发消息给 {} 人，成功 {}，失败 {}", sessionUsername, toUsers.size(), successCount, failedUsers.size());
    }

    /**
     * 处理点对点消息
     */
    private void handleP2PMessage(ChatMessage chatMessage) {
        String senderUsername = chatMessage.getSenderUsername();
        String receiverUsername = chatMessage.getReceiverUsername();

        if (receiverUsername == null || receiverUsername.isEmpty()) {
            return;
        }

        logger.info("P2P消息: {} -> {}", senderUsername, receiverUsername);

        saveMessageToDatabase(chatMessage);

        WebSocketSession receiverSession = onlineUsers.get(receiverUsername);
        if (receiverSession != null && receiverSession.isOpen()) {
            try {
                receiverSession.sendMessage(new TextMessage(gson.toJson(chatMessage)));
            } catch (Exception e) {
                logger.error("转发消息给 {} 失败: {}", receiverUsername, e.getMessage());
            }
        }

        WebSocketSession senderSession = onlineUsers.get(senderUsername);
        if (senderSession != null && senderSession.isOpen()) {
            try {
                senderSession.sendMessage(new TextMessage(gson.toJson(chatMessage)));
            } catch (Exception e) {
                logger.error("回发消息给 {} 失败: {}", senderUsername, e.getMessage());
            }
        }
    }

    /**
     * 处理群聊消息
     */
    private void handleGroupMessage(ChatMessage chatMessage) {
        String senderUsername = chatMessage.getSenderUsername();
        logger.info("群聊消息: {}", senderUsername);

        saveMessageToDatabase(chatMessage);

        String jsonMessage = gson.toJson(chatMessage);
        onlineUsers.forEach((username, session) -> {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(jsonMessage));
                } catch (Exception e) {
                    logger.error("广播消息给 {} 失败: {}", username, e.getMessage());
                }
            }
        });
    }

    // ==================== 连接关闭与异常处理 ====================

    /**
     * 连接关闭后调用
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String sessionId = session.getId();
        String username = sessionUserMap.get(sessionId);

        if (username != null) {
            onlineUsers.remove(username);
            sessionUserMap.remove(sessionId);
            userRoleMap.remove(username);
            mutedUsers.remove(username);

            try {
                userMapper.updateStatus(username, 0);
            } catch (Exception e) {
                logger.error("更新用户 {} 离线状态失败: {}", username, e.getMessage());
            }

            logger.info("用户 {} 下线，当前在线人数: {}", username, onlineUsers.size());
            broadcastOnlineUsers();
        }

        logger.info("WebSocket 连接关闭，Session ID: {}, 状态: {}", sessionId, status);
    }

    /**
     * 传输错误处理
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String sessionId = session.getId();
        String username = sessionUserMap.get(sessionId);

        logger.error("WebSocket 传输错误，Session ID: {}, 用户: {}, 错误: {}",
                sessionId, username, exception.getMessage());

        if (username != null) {
            onlineUsers.remove(username);
            sessionUserMap.remove(sessionId);
            userRoleMap.remove(username);
            mutedUsers.remove(username);

            try {
                userMapper.updateStatus(username, 0);
            } catch (Exception e) {
                logger.error("更新用户 {} 状态失败: {}", username, e.getMessage());
            }

            broadcastOnlineUsers();
        }

        if (session.isOpen()) {
            try {
                session.close();
            } catch (Exception e) {
                logger.error("关闭Session失败: {}", e.getMessage());
            }
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 广播在线用户列表
     */
    private void broadcastOnlineUsers() {
        try {
            List<Map<String, Object>> userList = new ArrayList<>();

            // 添加客服
            Map<String, Object> serviceUser = new HashMap<>();
            serviceUser.put("username", SERVICE_ACCOUNT);
            serviceUser.put("role", "service");
            serviceUser.put("online", true);
            userList.add(serviceUser);

            // 添加在线用户（含角色信息）
            onlineUsers.forEach((username, session) -> {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("username", username);
                userInfo.put("role", userRoleMap.getOrDefault(username, "user"));
                userInfo.put("online", true);
                userList.add(userInfo);
            });

            ChatMessage onlineListMessage = new ChatMessage();
            onlineListMessage.setType("ONLINE_LIST");
            onlineListMessage.setContent(gson.toJson(userList));
            onlineListMessage.setTimestamp(System.currentTimeMillis());

            String jsonMessage = gson.toJson(onlineListMessage);

            onlineUsers.forEach((username, session) -> {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(new TextMessage(jsonMessage));
                    } catch (Exception e) {
                        logger.error("广播在线列表给 {} 失败: {}", username, e.getMessage());
                    }
                }
            });

            logger.info("在线用户列表已广播: {} 人在线", onlineUsers.size());
        } catch (Exception e) {
            logger.error("广播在线用户列表失败: {}", e.getMessage());
        }
    }

    /**
     * 检查用户是否为管理员
     */
    private boolean isAdmin(String username) {
        String role = userRoleMap.get(username);
        return "admin".equals(role);
    }

    /**
     * 检查用户是否被禁言
     */
    private boolean isMuted(String username) {
        Long unmuteTime = mutedUsers.get(username);
        if (unmuteTime == null) return false;

        if (System.currentTimeMillis() > unmuteTime) {
            mutedUsers.remove(username); // 自动解禁
            return false;
        }
        return true;
    }

    /**
     * 从 WebSocket Session 中提取用户名
     */
    private String extractUsername(WebSocketSession session) {
        try {
            String query = session.getUri().getQuery();
            if (query != null && query.contains("username=")) {
                String[] params = query.split("&");
                for (String param : params) {
                    if (param.startsWith("username=")) {
                        return param.substring("username=".length());
                    }
                }
            }
        } catch (Exception e) {
            logger.error("提取用户名失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 发送错误消息给客户端
     */
    private void sendErrorMessage(WebSocketSession session, String errorMessage) {
        try {
            ChatMessage errorMsg = new ChatMessage();
            errorMsg.setType("ERROR");
            errorMsg.setContent(errorMessage);
            errorMsg.setTimestamp(System.currentTimeMillis());

            if (session.isOpen()) {
                session.sendMessage(new TextMessage(gson.toJson(errorMsg)));
            }
        } catch (Exception e) {
            logger.error("发送错误消息失败: {}", e.getMessage());
        }
    }

    /**
     * 异步保存消息到数据库
     */
    private void saveMessageToDatabase(ChatMessage chatMessage) {
        new Thread(() -> {
            try {
                Message message = new Message();

                Long senderId = getUserIdByUsername(chatMessage.getSenderUsername());
                Long receiverId = null;

                if ("P2P".equals(chatMessage.getType()) && chatMessage.getReceiverUsername() != null) {
                    receiverId = getUserIdByUsername(chatMessage.getReceiverUsername());
                }

                message.setSenderId(senderId);
                message.setReceiverId(receiverId);
                message.setMessageType(chatMessage.getType());
                message.setContent(chatMessage.getContent());
                message.setFileUrl(chatMessage.getFileUrl());
                message.setSendTime(new Date(chatMessage.getTimestamp()));
                message.setIsRead(0);

                messageMapper.insertMessage(message);
            } catch (Exception e) {
                logger.error("保存消息到数据库失败: {}", e.getMessage(), e);
            }
        }).start();
    }

    private Long getUserIdByUsername(String username) {
        try {
            return userMapper.findByUsername(username).getId();
        } catch (Exception e) {
            logger.error("查询用户 {} 的ID失败: {}", username, e.getMessage());
            return null;
        }
    }

    /**
     * 获取当前在线用户数量
     */
    public static int getOnlineUserCount() {
        return onlineUsers.size();
    }

    /**
     * 获取所有在线用户列表
     */
    public static List<String> getOnlineUserList() {
        return new ArrayList<>(onlineUsers.keySet());
    }
}
