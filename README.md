# 校园即时通信与文件传输系统

## 项目简介

本项目是一个基于 **Spring Boot 3.0.2 + WebSocket + MyBatis + MySQL** 的校园即时通信与文件传输系统，面向课程设计/教学演示场景。系统提供用户登录注册、公共聊天室、点对点私聊、在线用户列表同步、聊天记录持久化、文件上传下载、管理员控制台、敏感词管理、审计日志等功能。

主要功能：

- 用户登录、注册、用户状态管理
- WebSocket 实时双向通信
- 公共聊天室（群聊）与点对点私聊（P2P）
- 在线用户列表实时同步
- 聊天历史记录查询
- 文件上传、下载与文件类型/大小校验
- 管理员后台：用户列表、封禁/解封、踢人、禁言、系统公告、敏感词管理、审计日志
- 基础安全防护：身份校验、敏感词过滤、消息长度限制、危险文件类型拦截、MyBatis 参数化查询

访问入口：

- 聊天系统首页：`http://localhost:8080/`
- 管理控制台：登录管理员账号后在页面中进入，或访问 `http://localhost:8080/admin.html`
- 答辩展示页：项目根目录下的 `index.html` 是独立 PPT/展示页面，可直接用浏览器打开

## 技术栈

### 后端

- Java 17
- Spring Boot 3.0.2
- Spring Web
- Spring WebSocket
- MyBatis Spring Boot Starter 3.0.0
- MySQL Connector/J 8.0.33
- Gson
- Lombok
- Commons FileUpload / Commons IO

### 前端

- HTML5 / CSS3 / 原生 JavaScript
- Tailwind CSS CDN
- WebSocket API

### 数据库

- MySQL 5.7+ / 8.x
- 默认数据库名：`design`
- 默认数据库账号：`design`
- 默认数据库密码：`design`

> 当前 `application.properties` 使用 MySQL 配置。项目根目录中存在旧的 `campus_chat.db` 文件，但当前源码和依赖以 MySQL 为准。

## 运行环境

建议环境：

- JDK 17（`pom.xml` 中 source/target 均为 17）
- Maven 3.6+
- MySQL 5.7+ 或 MySQL 8.x（也可使用 phpStudy 等本地集成环境）
- 支持 WebSocket 的现代浏览器：Chrome / Edge / Firefox 等

环境检查命令：

```bash
java -version
mvn -version
mysql --version
```

## 项目结构

```text
design/
├── pom.xml                              # Maven 依赖与构建配置
├── README.md                            # 项目说明
├── schema_upgrade.sql                   # 安全加固相关数据库升级脚本
├── campus_chat.db                       # 历史遗留 SQLite 数据文件（当前默认不用）
├── index.html                           # 独立答辩/展示页面
├── uploads/                             # 文件上传保存目录
├── docs/                                # 项目文档、报告、测试说明
└── src/
    ├── main/
    │   ├── java/org/example/design/
    │   │   ├── DesignApplication.java   # Spring Boot 启动类
    │   │   ├── config/                  # 数据库、WebSocket 配置
    │   │   ├── controller/              # REST 控制器
    │   │   ├── dto/                     # WebSocket 消息 DTO
    │   │   ├── entity/                  # 实体类
    │   │   ├── mapper/                  # MyBatis Mapper 接口
    │   │   ├── security/                # 管理员拦截器、敏感词过滤
    │   │   └── websocket/               # WebSocket 处理器
    │   └── resources/
    │       ├── application.properties   # 应用配置
    │       ├── schema.sql               # MySQL 初始化脚本
    │       ├── mapper/                  # MyBatis XML 映射文件
    │       └── static/                  # 前端页面与静态资源
    └── test/                            # 测试代码
```

## 依赖安装

项目使用 Maven 管理依赖。进入项目根目录后执行：

```bash
mvn clean compile
```

如需打包：

```bash
mvn clean package
```

若只想打包、不执行测试：

```bash
mvn clean package -DskipTests
```

生成的 JAR 包位置：

```text
target/design-0.0.1-SNAPSHOT.jar
```

## 数据库初始化

当前配置文件 `src/main/resources/application.properties` 中的数据库连接为：

```properties
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.url=jdbc:mysql://localhost:3306/design?useSSL=false&serverTimezone=UTC&characterEncoding=utf8
spring.datasource.username=design
spring.datasource.password=design
spring.sql.init.mode=never
```

### 1. 创建数据库和用户

可在 MySQL 中执行以下 SQL（如已存在可跳过）：

```sql
CREATE DATABASE IF NOT EXISTS design DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'design'@'localhost' IDENTIFIED BY 'design';
GRANT ALL PRIVILEGES ON design.* TO 'design'@'localhost';
FLUSH PRIVILEGES;
```

### 2. 导入基础表和示例数据

```bash
mysql -u design -pdesign design < src/main/resources/schema.sql
```

### 3. 导入安全加固升级脚本（可选但推荐）

如果数据库中还没有管理员审计日志表、敏感词表、用户角色/封禁字段，请执行：

```bash
mysql -u design -pdesign design < schema_upgrade.sql
```

> 注意：`schema_upgrade.sql` 中包含 `ALTER TABLE`，重复执行可能因为字段已存在而报错。执行前建议先备份数据库，或确认目标字段/表是否已存在。

## 启动命令

### 开发模式启动

```bash
mvn spring-boot:run
```

启动成功后访问：

```text
http://localhost:8080/
```

### JAR 方式启动

```bash
mvn clean package
java -jar target/design-0.0.1-SNAPSHOT.jar
```

### 修改端口

默认端口为 `8080`。如端口被占用，可修改：

```properties
server.port=8081
```

## 测试命令

执行单元/集成测试：

```bash
mvn test
```

执行完整构建并测试：

```bash
mvn clean verify
```

当前测试类：

- `src/test/java/org/example/design/DesignApplicationTests.java`：Spring Boot 上下文加载测试

> 测试会加载 Spring 上下文，若本地 MySQL 未启动、数据库账号不存在或表结构未初始化，可能导致测试失败。请先完成数据库初始化，或为测试环境单独配置测试数据库。

## 示例账号与示例数据

`src/main/resources/schema.sql` 预置了以下用户：

| 用户名 | 密码 | 昵称 | 角色 | 说明 |
| --- | --- | --- | --- | --- |
| `admin` | `123456` | 系统管理员 | admin | 管理员账号 |
| `student1` | `123456` | 张三 | user | 学生测试账号 |
| `student2` | `123456` | 李四 | user | 学生测试账号 |
| `student3` | `123456` | 王五 | user | 学生测试账号 |
| `teacher1` | `123456` | 刘老师 | user | 教师测试账号 |

预置消息数据：

- `student1` 与 `student2` 的 P2P 私聊消息
- 公共聊天室的群聊消息

前端登录页提供了快速登录按钮，可直接使用管理员、张三、李四、王五账号登录。

> 当前密码以明文形式存储，仅适用于课程设计和本地演示。生产环境应使用 BCrypt/Argon2 等方式加密保存密码。

## 常用接口

### 用户接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/api/user/login` | 用户登录 |
| `POST` | `/api/user/register` | 用户注册 |
| `GET` | `/api/user/online` | 获取在线用户 |
| `GET` | `/api/user/all` | 获取所有用户 |
| `GET` | `/api/user/{username}` | 根据用户名查询用户 |

登录示例：

```json
{
  "username": "student1",
  "password": "123456"
}
```

### 消息接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/api/message/group?limit=50` | 获取群聊历史 |
| `GET` | `/api/message/history/{senderId}/{receiverId}` | 获取两名用户的私聊历史 |
| `GET` | `/api/message/user/{userId}` | 获取指定用户相关消息 |

### 文件接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/api/file/upload` | 上传文件 |
| `GET` | `/api/file/download/{filename}` | 下载文件 |
| `GET` | `/api/file/info/{filename}` | 查看文件信息 |
| `DELETE` | `/api/file/delete/{filename}` | 删除文件 |

文件上传参数：

- `file`：上传文件
- `senderUsername`：发送者用户名，可选
- `receiverUsername`：接收者用户名，可选

文件上传限制：

- 代码层限制最大 50MB
- Spring Multipart 配置最大 100MB
- 禁止上传 `.exe`、`.bat`、`.cmd`、`.sh`、`.jar`、`.war`、`.jsp`、`.asp`、`.aspx`、`.php`、`.js` 等危险扩展名

### 管理员接口

管理员接口需要请求头：

```http
X-Admin-User: admin
```

常用接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/api/admin/dashboard` | 管理面板统计 |
| `GET` | `/api/admin/users?page=1&size=50` | 分页查询用户 |
| `POST` | `/api/admin/ban` | 封禁/解封用户 |
| `GET` | `/api/admin/audit-logs` | 查询审计日志 |
| `GET` | `/api/admin/sensitive-words` | 查询敏感词 |
| `POST` | `/api/admin/sensitive-words` | 添加敏感词 |
| `DELETE` | `/api/admin/sensitive-words/{id}` | 删除敏感词 |

### WebSocket 接口

WebSocket 地址：

```text
ws://localhost:8080/ws-chat?username={用户名}
```

示例：

```text
ws://localhost:8080/ws-chat?username=student1
```

普通消息示例：

```json
{
  "type": "P2P",
  "senderUsername": "student1",
  "receiverUsername": "student2",
  "content": "你好，李四！"
}
```

群聊消息示例：

```json
{
  "type": "GROUP",
  "senderUsername": "student1",
  "content": "大家好！"
}
```

支持的消息类型包括：

- `P2P`：点对点私聊
- `GROUP`：公共聊天室群聊
- `MASS_MSG`：框选群发
- `ONLINE_LIST`：服务端推送在线用户列表
- `ADMIN_KICK`：管理员踢人
- `ADMIN_MUTE`：管理员禁言
- `SYSTEM_ANNOUNCEMENT`：系统公告
- `ERROR`：错误消息

## 示例操作流程

### 多用户聊天演示

1. 启动 MySQL 并初始化数据库。
2. 执行 `mvn spring-boot:run` 启动后端。
3. 浏览器打开 `http://localhost:8080/`。
4. 使用 `student1 / 123456` 登录一个窗口。
5. 使用隐身窗口或另一个浏览器，使用 `student2 / 123456` 登录。
6. 在公共聊天室发送消息，观察两端实时显示。
7. 点击在线用户列表中的用户，切换到私聊并发送 P2P 消息。
8. 点击附件按钮上传允许类型的文件，接收端点击链接下载。
9. 点击“历史记录”查看群聊或私聊历史。

### 管理员演示

1. 使用 `admin / 123456` 登录。
2. 进入管理后台或访问 `http://localhost:8080/admin.html`。
3. 查看仪表盘、用户列表、在线监控。
4. 对在线用户执行踢出、禁言操作。
5. 添加或删除敏感词，发送包含敏感词的消息验证过滤效果。
6. 查看管理员操作审计日志。

## 已知问题与注意事项

1. **README 旧内容曾存在编码乱码**  
   已将说明文档统一整理为 UTF-8 中文内容。如果在 IDE 中仍显示乱码，请确认文件编码为 UTF-8。

2. **数据库配置与旧文档/旧文件不完全一致**  
   当前 `application.properties` 使用 MySQL；项目根目录存在 `campus_chat.db`，属于历史遗留数据文件，不是当前默认运行依赖。

3. **数据库不会自动初始化**  
   当前 `spring.sql.init.mode=never`，首次运行前需要手动执行 `schema.sql`，安全加固功能还需要按需执行 `schema_upgrade.sql`。

4. **测试依赖本地数据库环境**  
   `mvn test` 会加载 Spring Boot 上下文，如 MySQL 未启动或账号/表结构不匹配，测试可能失败。

5. **密码明文存储**  
   示例账号密码为明文，仅适合课程设计演示。真实项目应使用密码哈希、登录限流和更完整的认证授权机制。

6. **管理员接口鉴权较轻量**  
   管理接口主要通过 `X-Admin-User` 请求头和数据库角色判断，适用于本地演示。生产环境应使用 Session/JWT、CSRF 防护和更严格的权限校验。

7. **WebSocket 允许跨域**  
   `WebSocketConfig` 中允许所有来源连接，方便本地演示。正式部署时建议限制可信域名。

8. **文件存储为本地目录**  
   上传文件保存到 `uploads/`，没有对象存储、病毒扫描、访问权限隔离和定期清理机制。正式环境需补充这些能力。

9. **上传文件扩展名白名单未完全启用**  
   代码中定义了允许扩展名集合，但当前主要执行危险扩展名黑名单拦截。若需要更严格控制，可改为白名单校验。

10. **异步保存消息使用手动创建线程**  
    WebSocket 消息持久化中使用 `new Thread(...)` 异步写库。高并发场景建议改为线程池或消息队列。

11. **前端依赖 Tailwind CDN**  
    `src/main/resources/static/index.html` 引用了 Tailwind CDN，离线环境或网络受限时样式加载可能受影响。

## 常见问题

### 端口 8080 被占用

Windows：

```bash
netstat -ano | findstr :8080
taskkill /F /PID <PID>
```

或修改 `application.properties`：

```properties
server.port=8081
```

### MySQL 连接失败

检查以下内容：

- MySQL 服务是否启动
- 是否已创建 `design` 数据库
- 用户名和密码是否与 `application.properties` 一致
- MySQL 是否允许本机 `localhost` 连接
- 数据库字符集是否为 UTF-8/UTF-8MB4

### WebSocket 连接失败

检查以下内容：

- 后端是否已启动
- 浏览器是否访问同一个端口
- 用户是否已存在且未被封禁
- WebSocket URL 是否包含 `username` 参数
- 浏览器控制台是否有网络或跨域错误

### 上传文件失败

检查以下内容：

- 文件是否为空
- 文件大小是否超过 50MB
- 文件扩展名是否属于禁止类型
- 项目根目录是否有 `uploads/` 写入权限

## 课程设计说明

本项目用于课程设计、学习交流和本地演示，不建议直接用于生产环境。如需上线，应补充：

- 密码哈希与正式认证授权
- HTTPS/WSS
- 数据库迁移工具（Flyway/Liquibase）
- 完整单元测试、接口测试、端到端测试
- 日志脱敏与安全审计
- 文件安全扫描与权限隔离
- Docker 化部署与环境变量配置
