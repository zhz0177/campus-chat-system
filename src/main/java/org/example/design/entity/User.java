package org.example.design.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String avatar;
    private Integer status; // 0-离线, 1-在线
    private Integer enabled; // 0-禁用, 1-启用
    private String role; // user-普通用户, admin-管理员
    private Integer isBanned; // 0-正常, 1-封禁
    private Date lastLoginTime;
    private Date createdAt;
    private Date updatedAt;
}
