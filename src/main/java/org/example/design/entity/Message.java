package org.example.design.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 消息实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private Long id;
    private Long senderId;
    private Long receiverId;
    private String senderUsername;
    private String receiverUsername;
    private String messageType; // P2P-点对点, GROUP-群聊
    private String content;
    private String fileUrl;
    private Date sendTime;
    private Integer isRead; // 0-未读, 1-已读
}
