-- ===============================================
-- 校园即时通信与文件传输系统 - 数据库初始化脚本
-- 数据库类型: MySQL 5.7.26
-- 创建日期: 2026-06-15
-- ===============================================

-- 用户表：存储用户信息
DROP TABLE IF EXISTS users;
CREATE TABLE users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(100),
    email VARCHAR(100),
    avatar VARCHAR(255),
    status INT DEFAULT 0,
    enabled INT DEFAULT 1,
    role VARCHAR(20) DEFAULT 'user',
    is_banned INT DEFAULT 0,
    last_login_time TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 创建用户名索引
CREATE INDEX idx_username ON users(username);
CREATE INDEX idx_status ON users(status);

-- 消息历史记录表：存储所有聊天消息
DROP TABLE IF EXISTS messages;
CREATE TABLE messages (
    id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    receiver_id INT,
    message_type VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    file_url VARCHAR(500),
    send_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read INT DEFAULT 0,
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (receiver_id) REFERENCES users(id)
);

-- 创建消息查询索引
CREATE INDEX idx_sender ON messages(sender_id);
CREATE INDEX idx_receiver ON messages(receiver_id);
CREATE INDEX idx_type ON messages(message_type);
CREATE INDEX idx_time ON messages(send_time);

-- 文件传输记录表：存储文件传输信息
DROP TABLE IF EXISTS file_transfers;
CREATE TABLE file_transfers (
    id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    receiver_id INT,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT,
    file_type VARCHAR(50),
    upload_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status INT DEFAULT 0,
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (receiver_id) REFERENCES users(id)
);

-- 创建文件传输索引
CREATE INDEX idx_file_sender ON file_transfers(sender_id);
CREATE INDEX idx_file_receiver ON file_transfers(receiver_id);

-- ===============================================
-- 初始化预置用户数据
-- ===============================================

INSERT INTO users (username, password, nickname, email, status, role) VALUES
('admin', '123456', '系统管理员', 'admin@campus.com', 0, 'admin'),
('student1', '123456', '张三', 'zhangsan@campus.com', 0, 'user'),
('student2', '123456', '李四', 'lisi@campus.com', 0, 'user'),
('student3', '123456', '王五', 'wangwu@campus.com', 0, 'user'),
('teacher1', '123456', '刘老师', 'teacher.liu@campus.com', 0, 'user');

-- 插入测试消息数据
INSERT INTO messages (sender_id, receiver_id, message_type, content) VALUES
(2, 3, 'P2P', '你好，李四！'),
(3, 2, 'P2P', '你好，张三！'),
(2, NULL, 'GROUP', '大家好，这是一条群消息！'),
(4, NULL, 'GROUP', '欢迎大家来到校园聊天室！');

-- ===============================================
-- 数据库初始化完成
-- ===============================================
