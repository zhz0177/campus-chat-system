package org.example.design.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

/**
 * 管理员审计日志实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditLog {
    private Long id;
    private String adminUsername;
    private String action;       // KICK, BAN, UNBAN, ANNOUNCEMENT, MUTE
    private String targetUser;
    private String details;
    private String ipAddress;
    private Date createdAt;
}
