package org.example.design.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * WebSocket 聊天消息传输对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private String type;          // 消息类型: P2P, GROUP, MASS_MSG, ONLINE_LIST, LOGIN, ADMIN_KICK, ADMIN_MUTE, SYSTEM_ANNOUNCEMENT, ANNOUNCEMENT, KICKED, MUTED, ADMIN_RESULT, ERROR
    private String senderUsername;
    private String receiverUsername;
    private String content;
    private String fileUrl;
    private Long timestamp;

    // 管理员控制字段
    private String target;        // ADMIN_KICK/ADMIN_MUTE 的目标用户名
    private Integer duration;     // ADMIN_MUTE 的禁言时长（秒）

    // 群发消息字段
    private List<String> toUsers; // MASS_MSG 的目标用户列表
}
