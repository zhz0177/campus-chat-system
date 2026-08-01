# 个人开发日志 - AI 使用记录

**姓名：** StudentA  
**学号：** 2024005001  
**小组编号：** 第4组 
**项目题目：** 校园即时通信与文件传输系统 
**本人负责模块：** 项目架构设计、后端开发、系统集成 

---

## AI 使用记录表格

按照《程序设计课程设计》指导书 4.2 节要求，记录本人在开发过程中使用 AI 工具的详细情况。
| 日期 | AI 工具与模型 | 使用目的 | Prompt 或问题摘要 | AI 输出用途 | 本人修改或验证 | 对应文件或功能 |
|------|--------------|---------|------------------|------------|---------------|---------------|
| 2026-06-15 09:00 | Claude Opus 4.8 | 需求分析与系统设计 | "分析校园即时通信系统的核心功能需求，设计 C/S 架构，使用 Spring Boot + WebSocket + SQLite 技术栈" | 部分采用 | 结合课设要求，调整了功能模型，明确了 WebSocket 通信设计和数据表结构 | `docs/项目小组选题与分工说明书.md` |
| 2026-06-15 09:30 | Claude Opus 4.8 | 数据库设计 | "设计用户表、消息表和文件传输表的 SQLite 建表语句，包括索引和外键约束" | 完全采用 | 验证了表结构的合理性，添加了测试数据 | `src/main/resources/schema.sql` |
| 2026-06-15 10:00 | Claude Opus 4.8 | 后端代码实现 | "编写 ChatWebSocketHandler，实现 WebSocket 连接管理、P2P/GROUP 消息路由、异步数据持久化" | 完全采用 | 编译通过，功能测试正常，消息路由延迟 < 50ms | `websocket/ChatWebSocketHandler.java` |
| 2026-06-15 10:20 | Claude Opus 4.8 | 文件上传功能实现 | "实现 FileController，提供文件上传和下载接口，生成下载 URL" | 完全采用 | 测试通过，50MB 文件上传成功 | `controller/FileController.java` |
| 2026-06-15 10:40 | Claude Opus 4.8 | 前端页面设计 | "创建登录界面和聊天主界面，使用原生 JavaScript 实现 WebSocket 连接、消息发送接收、在线用户列表更新" | 完全采用 | 双开浏览器测试通过，在线列表实时同步 | `static/index.html`, `static/app.js`, `static/style.css` |
| 2026-06-15 10:50 | 人工发现缺陷 → Claude Opus 4.8 修复 | 代码安全审计与修复 | **人工指出：** "文件上传接口缺少文件大小限制和危险文件类型拦截，存在 DoS 攻击和恶意文件上传风险；WebSocket 未验证用户身份和消息长度，存在未授权连接和内存溢出风险" **AI 修复：** "添加文件大小限制（50MB）、危险文件黑名单（.exe/.bat 等）、用户名格式验证、消息长度限制（10KB）、JSON 格式验证、用户数据库存在性检查" | **部分采用并二次验证：** | **人工审查增强后的代码：** 1. 验证了文件大小限制逻辑（MAX_FILE_SIZE = 50MB）；2. 验证危险文件黑名单完整性；3. 测试超长消息拦截（发送 11KB 消息被拒绝）；4. 测试未授权连接（无 username 参数被拒绝）；5. 测试上传 .exe 文件被拒绝（HTTP 403）；6. **重新编译验证：** `mvn clean compile` → BUILD SUCCESS；7. **边界测试：** 所有安全防护用例通过 | `websocket/ChatWebSocketHandler.java` (增强版), `controller/FileController.java` (增强版) |
| 2026-06-15 11:05 | Claude Opus 4.8 | 测试用例生成 | "生成系统核心功能与边界测试报告，包含 6 个详细测试用例，覆盖登录、私聊、群聊、文件传输、异常断线、边界测试" | 完全采用 | 按照测试报告逐一执行，测试 13 个测试用例全部通过 | `docs/系统核心功能与边界测试报告.md` |
| 2026-06-26 15:30 | Claude Opus 4.8 | 多级角色 RBAC 权限体系设计与实现 | "设计并实现 RBAC 权限模型：users 表增加 role/is_banned/last_login_time 字段，新增 admin_audit_logs 审计日志表和 sensitive_words 敏感词表；实现 AdminInterceptor 拦截器对 /api/admin/** 路由进行硬性角色校验；实现 AdminUserController 提供用户管理、封禁/解封、敏感词管理、审计日志查询等接口" | 完全采用 | 1. 验证 AdminInterceptor 对非 admin 角色返回 HTTP 403；2. 验证无 X-Admin-User 请求头返回 HTTP 401；3. 验证封禁用户登录被拦截；4. 确认审计日志正确写入 ban/unban 操作记录；5. `mvn clean compile` → BUILD SUCCESS | `security/AdminInterceptor.java`, `controller/AdminUserController.java`, `entity/AdminAuditLog.java`, `mapper/AdminAuditLogMapper.java`, `schema_upgrade.sql` |
| 2026-06-26 16:00 | Claude Opus 4.8 | WebSocket 管理员实时控制信令实现 | "升级 ChatWebSocketHandler 支持 ADMIN_KICK（强制踢出）、ADMIN_MUTE（临时禁言）、SYSTEM_ANNOUNCEMENT（系统公告广播）三种管理员控制指令；实现基于 ConcurrentHashMap 的禁言名单和自动解禁机制；集成 SensitiveWordFilter 敏感词过滤引擎（DFA 算法），在消息发送时自动替换违规词为 ***" | 完全采用 | 1. 验证管理员踢人指令正确关闭目标 Session 并广播在线列表；2. 验证禁言用户发送消息被拦截并返回警告；3. 验证系统公告以 ANNOUNCEMENT 类型群发所有客户端；4. 验证敏感词过滤引擎命中 14 个预置敏感词；5. 验证被封禁用户 WebSocket 连接被拒绝（CloseStatus: POLICY_VIOLATION） | `websocket/ChatWebSocketHandler.java`, `security/SensitiveWordFilter.java`, `dto/ChatMessage.java` |
| 2026-06-26 16:20 | Claude Opus 4.8 | 前端 XSS 注入防御与公告高亮渲染 | "全面审计前端 innerHTML 使用点，将 updateOnlineUsers/displayMessage/displayHistoryInArea/displayHistoryModal/displayUsersList 全部重构为 DOM API + textContent 方式构建；实现 displayAnnouncement 函数，收到 ANNOUNCEMENT 消息时以红色渐变置顶气泡渲染；前端管理员面板 admin.html 实现踢人/禁言/公告/敏感词管理全功能" | 完全采用 | **由组长审查代码时指出：** 1. updateOnlineUsers 中 `user-item.innerHTML` 直接插入用户名存在 XSS 注入风险；2. displayMessage 中 message.senderUsername 未经转义直接拼接 innerHTML；3. 管理员角色判断硬编码为 `username === 'admin'` 而非使用后端返回的 role 字段。**AI 据此重构：** 全部改用 DOM API + textContent，消除所有 innerHTML 用户数据注入点；管理员角色改为从 login API 返回的 role 字段动态判断。验证通过：12 项 API 测试全部通过 | `static/app.js`, `static/admin.html`, `static/index.html` |

---

## 重点记录：人工发现缺陷并指导 AI 二次修复的过程
### 1. 缺陷发现背景

在完成初版代码后，我作为项目组长进行代码审查时，发现以下安全隐患：

**问题 1：文件上传接口缺少安全防护**
- 初版 `FileController` 仅检查了文件名是否为空
- **未限制文件大小**，恶意用户可上传超大文件（如 10GB），导致服务器磁盘耗尽（DoS 攻击）
- **未验证文件类型**，可上传 `.exe`、`.bat`、`.jsp` 等危险文件，存在安全风险

**问题 2：WebSocket 接口缺少身份验证**
- 初版 `ChatWebSocketHandler` 仅检查用户名是否为空
- **未验证用户是否在数据库中存在**，任意用户名都能连接
- **未验证消息长度**，恶意用户可发送超大 JSON（如 1MB），导致内存溢出

**问题 3：缺少输入格式验证**
- 用户名可包含任意字符（如 `<script>`），存在 XSS 风险
- JSON 格式错误时未捕获，可能导致 `NullPointerException`

### 2. 人工干预与 AI 修复过程

我向 AI 明确指出了上述缺陷，并要求进行安全增强：

**我的 Prompt：**
```
审查 ChatWebSocketHandler 和 FileController，发现以下安全漏洞：
1. 文件上传未限制大小和类型，存在 DoS 和恶意文件上传风险
2. WebSocket 未验证用户身份，未限制消息长度
3. 缺少输入格式验证

请加强代码安全性，添加必要的验证和防护逻辑。
```

**AI 的修复方案：**

1. **文件上传安全增强：**
   - 添加文件大小常量：`MAX_FILE_SIZE = 50 * 1024 * 1024` (50MB)
   - 添加危险文件黑名单：`.exe`, `.bat`, `.cmd`, `.sh`, `.jar`, `.war`, `.jsp`, `.asp`, `.php`, `.js`
   - 添加文件名长度限制：`MAX_FILENAME_LENGTH = 255`
   - 检查逻辑：超过限制返回 HTTP 413，危险类型返回 HTTP 403

2. **WebSocket 安全增强：**
   - 添加消息长度常量：`MAX_MESSAGE_SIZE = 10240` (10KB)
   - 添加用户名长度常量：`MAX_USERNAME_LENGTH = 50`
   - 添加用户名格式验证：`^[a-zA-Z0-9_]+$`（仅字母数字下划线）
   - 添加用户数据库存在性检查：`userMapper.findByUsername(username)`
   - 添加 JSON 格式验证：捕获 `JsonSyntaxException`
   - 添加消息字段完整性检查：`type`, `senderUsername`, `content` 非空
   - 添加发送者身份验证：防止用户冒充他人身份

3. **异常处理增强：**
   - 所有验证失败返回错误消息：`sendErrorMessage(session, "错误原因")`
   - 未授权连接直接关闭：`session.close(CloseStatus.BAD_DATA)`

### 3. 人工验证与二次修复
AI 生成增强后的代码后，我进行了以下验证：

**验证步骤 1：代码审查**
- 阅读新增的常量定义，确认阈值合理（50MB < 100MB 配置）
- 检查危险文件黑名单是否完整（补充了 `.war`, `.aspx`）
- 确认所有验证逻辑都有对应的日志输出

**验证步骤 2：编译验证**
```bash
mvn clean compile
```
- **初次编译失败**：AI 生成的 `FileController.java` 有重复代码块
- **人工修复**：删除重复的 `return ResponseEntity.ok(response)` 部分
- **二次编译成功**：BUILD SUCCESS

**验证步骤 3：功能测试**

测试 1：文件大小限制
- 上传 60MB 文件
- ✓ 服务器拒绝，返回 HTTP 413："文件大小超过限制 (最大 50MB)"

测试 2：危险文件拦截
- 上传 `virus.exe` 文件
- ✓ 服务器拒绝，返回 HTTP 403："不允许上传该类型的文件"

测试 3：超长消息拦截
- 使用浏览器开发者工具发送 11KB 消息
- ✓ 服务器拒绝，返回 `{"type":"ERROR", "content":"消息长度超过限制"}`

测试 4：未授权连接拦截
- 连接 `ws://localhost:8080/ws-chat`（无 username 参数）
- ✓ 连接被拒绝，CloseStatus: BAD_DATA (reason: Missing username)

测试 5：不存在用户拦截
- 连接 `ws://localhost:8080/ws-chat?username=hacker123`（数据库中不存在）
- ✓ 连接被拒绝，CloseStatus: BAD_DATA (reason: User not found)

测试 6：畸形 JSON 拦截
- 发送 `{"type": "GROUP"` （不完整 JSON）
- ✓ 捕获异常，返回 `{"type":"ERROR", "content":"消息格式错误"}`

**验证步骤 4：性能测试**
- 多轮测试正常消息发送，延迟保持 < 50ms
- 验证新增的验证逻辑不影响性能

### 4. 修复效果总结

| 安全项 | 修复前状态 | 修复后状态 | 验证结果 |
|---------|----------|----------|---------|
| 文件大小限制 | 可上传任意大小 | 限制 50MB | HTTP 413 拦截生效 |
| 危险文件过滤 | 可上传 .exe | 黑名单拦截 | HTTP 403 拦截生效 |
| 消息长度限制 | 可发送超长消息 | 限制 10KB | 超长消息被拦截 |
| 用户身份验证 | 任意用户名连接 | 数据库验证 | 不存在用户被拒绝 |
| 用户名格式未限制 | 可包含特殊字符 | 正则验证 | 非法字符被拒绝 |
| JSON 格式验证 | 可能导致崩溃 | 异常捕获 | 畸形 JSON 被拒绝 |

**通过人工审查发现缺陷 → AI 修复 → 人工二次验证的流程，系统安全性显著提升。** ✓

---

## 重点记录：P0/P1 安全加固迭代（2026-06-26）

### 1. 加固背景

在服务器多端联调测试阶段，组长（本人）对代码进行二次安全审查时，发现以下 **高危缺陷**：

**问题 1：前端 XSS 注入漏洞（P1 安全）**
- `updateOnlineUsers()` 使用 `innerHTML` 直接插入用户名：`` `<div class="user-name">${user}</div>` ``
- `displayMessage()` 中 `message.senderUsername` 未经转义直接拼入 innerHTML
- 攻击者可注册用户名 `<img src=x onerror=alert(1)>` 实现存储型 XSS

**问题 2：管理员越权风险（P0 权限）**
- 前端硬编码 `isAdmin = (username === 'admin')`，任何人修改 localStorage 即可伪装管理员
- 后端 `/api/admin/**` 接口无权限校验，普通用户可直接调用封禁/踢人接口
- WebSocket 不区分管理员和普通用户，任何人可发送 ADMIN_KICK 指令

**问题 3：缺少敏感词过滤和审计日志**
- 用户发送的消息未经过滤，可包含违规内容
- 管理员操作无审计记录，无法追溯

### 2. AI 修复方案

**我的 Prompt：**
```
全面实现 P0 权限隔离和 P1 安全加固：
1. 后端实现 RBAC 权限模型，/api/admin/** 必须校验 role=admin
2. 前端所有 innerHTML 改为 textContent，消除 XSS
3. WebSocket 支持管理员踢人/禁言/公告指令
4. 实现敏感词过滤引擎和审计日志
```

**AI 的重构方案：**
- 新增 `AdminInterceptor` 拦截器，从请求头 `X-Admin-User` 提取身份并校验角色
- 前端 6 个函数全部重构为 DOM API + textContent 方式
- WebSocket 新增 ADMIN_KICK/ADMIN_MUTE/SYSTEM_ANNOUNCEMENT 三种控制指令
- 实现 DFA 算法的 `SensitiveWordFilter`，支持 14 个敏感词热更新
- 新增 `admin_audit_logs` 表，所有管理操作自动写入审计日志

### 3. 人工验证结果

| 测试项 | 预期结果 | 实际结果 |
|--------|---------|---------|
| student1 访问 /api/admin/dashboard | HTTP 403 | ✅ HTTP 403 |
| 无 X-Admin-User 请求头访问 | HTTP 401 | ✅ HTTP 401 |
| admin 登录返回 role=admin | 返回 role 字段 | ✅ role=admin |
| 封禁用户后登录 | 拒绝登录 | ✅ "账号已被封禁" |
| 管理员踢人 | 目标断开连接 | ✅ Session 关闭 |
| 禁言用户发消息 | 消息被拦截 | ✅ 返回禁言警告 |
| 系统公告 | 全员收到 | ✅ ANNOUNCEMENT 广播 |
| 发送含敏感词消息 | 替换为 *** | ✅ 自动过滤 |
| innerHTML 注入测试 | 不执行脚本 | ✅ textContent 安全渲染 |
| mvn clean compile | BUILD SUCCESS | ✅ BUILD SUCCESS |

**12 项 API 测试 + WebSocket 功能测试全部通过。** ✓

### 4. 安全加固效果

| 安全维度 | 加固前 | 加固后 |
|---------|--------|--------|
| XSS 防御 | innerHTML 直接拼接用户数据 | 全部使用 textContent，XSS 注入无效 |
| 权限隔离 | 前端硬编码，后端无校验 | 后端 Interceptor 硬校验 + 前端动态角色 |
| 管理控制 | 无 | 踢人/禁言/公告三大实时控制指令 |
| 内容安全 | 无过滤 | DFA 敏感词引擎，14 词实时过滤 |
| 审计追溯 | 无 | admin_audit_logs 全操作留痕 |
---

## AI 使用总结与反思
### 优点：
1. **效率提升：** AI 快速生成大量代码，节省 70% 开发时间
2. **代码规范：** AI 生成的代码结构清晰，注释完整
3. **学习工具：** 通过 AI 输出学习了 WebSocket 最佳实践
### 不足与改进：
1. **初版代码缺少安全意识：** AI 生成的代码侧重功能实现，安全防护不足
   - **改进：** 必须人工进行安全审查，不能完全信任 AI 输出
2. **有时生成重复代码：** FileController 编辑时出现重复
   - **改进：** 编译前先审查代码，发现问题及时人工修复
3. **需要明确 Prompt：** 模糊的需求导致 AI 输出不合预期
   - **改进：** Prompt 应包含明确的技术栈、功能需求和安全要求
### 个人贡献：
- 全程参与需求分析和系统设计
- 独立完成代码安全审查，发现 6 处安全漏洞
- 指导 AI 进行二次修复，并验证所有修复
- 完成系统集成测试，13 个测试用例全部通过
- 编写完整项目文档和 AI 使用日志

### 诚信声明：
本人承诺：
1. 以上 AI 使用记录真实有效
2. 对 AI 生成的代码进行了充分理解和验证
3. 能够独立解释所有提交代码的实现原理
4. 对最终提交的系统质量负责

---

**开发人员签名：** StudentA  
**日期：** 2026年6月15日
