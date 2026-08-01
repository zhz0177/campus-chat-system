-- ============================================================
-- 校园即时通信系统 - 安全加固数据库升级脚本
-- 执行前请备份数据库！
-- ============================================================

-- 1. users 表增加字段：role, is_banned, last_login_time
ALTER TABLE users ADD COLUMN role VARCHAR(20) DEFAULT 'user' COMMENT '角色: user/admin';
ALTER TABLE users ADD COLUMN is_banned INT DEFAULT 0 COMMENT '封禁状态: 0正常, 1封禁';
ALTER TABLE users ADD COLUMN last_login_time DATETIME COMMENT '最后登录时间';

-- 将 admin 用户设置为管理员角色
UPDATE users SET role = 'admin' WHERE username = 'admin';

-- 2. 管理员审计日志表
CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_username VARCHAR(50) NOT NULL COMMENT '操作管理员用户名',
    action VARCHAR(50) NOT NULL COMMENT '操作类型: KICK/BAN/UNBAN/ANNOUNCEMENT/MUTE',
    target_user VARCHAR(50) COMMENT '目标用户',
    details TEXT COMMENT '操作详情',
    ip_address VARCHAR(100) COMMENT '操作IP',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    INDEX idx_admin_username (admin_username),
    INDEX idx_action (action),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员审计日志';

-- 3. 敏感词表
CREATE TABLE IF NOT EXISTS sensitive_words (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    word VARCHAR(100) NOT NULL UNIQUE COMMENT '敏感词',
    level INT DEFAULT 1 COMMENT '敏感等级: 1-一般, 2-严重, 3-极严重',
    enabled INT DEFAULT 1 COMMENT '是否启用: 0-禁用, 1-启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_word (word),
    INDEX idx_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词库';

-- 预置校园常见敏感词
INSERT INTO sensitive_words (word, level) VALUES
('代考', 2),
('代课', 2),
('作弊', 2),
('枪手', 2),
('答案', 1),
('替考', 2),
('挂科', 1),
('赌博', 3),
('色情', 3),
('毒品', 3),
('暴力', 2),
('诈骗', 3),
('传销', 3),
('翻墙', 2),
('VPN', 1),
('考试答案', 3),
('四六级答案', 3),
('论文代写', 3);
