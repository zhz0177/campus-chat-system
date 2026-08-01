// ==================== 全局变量 ====================
let ws = null;
let currentUsername = '';
let currentChatType = 'group';
let currentPrivateUser = null;
let onlineUsers = [];
let currentView = 'chat';
let isAdmin = false;
let massMsgMode = false;        // 框选群发模式开关
let massSelectedUsers = new Set(); // 群发选中的用户集合

// ==================== 页面初始化 ====================
window.onload = function() {
    console.log('页面加载完成');
    // 读取并应用用户保存的聊天背景
    applySavedChatBg();
};

// ==================== 背景切换功能 ====================

/**
 * 切换聊天背景
 */
function switchChatBg(theme) {
    const container = document.getElementById('message-container');
    if (!container) return;

    // 清除之前的自定义样式
    container.style.backgroundImage = '';
    container.style.backgroundSize = '';
    container.style.backgroundPosition = '';

    const themes = {
        'default': { bg: '#f8fafc', name: '经典灰' },
        'green':   { bg: '#f0fdf4', name: '护眼绿' },
        'yellow':  { bg: '#fffbeb', name: '温馨黄' },
        'dark':    { bg: '#0f172a', name: '暗夜黑' }
    };

    const t = themes[theme] || themes['default'];
    container.style.backgroundColor = t.bg;

    // 暗夜黑模式下调整文字颜色
    if (theme === 'dark') {
        container.classList.add('bg-dark-mode');
    } else {
        container.classList.remove('bg-dark-mode');
    }

    // 保存到 localStorage
    localStorage.setItem('chat_bg_theme', theme);
    localStorage.removeItem('chat_bg_url'); // 清除自定义URL

    closeBgMenu();
    console.log('聊天背景已切换为:', t.name);
}

/**
 * 应用自定义图片背景
 */
function applyCustomBg() {
    const urlInput = document.getElementById('custom-bg-url');
    const url = urlInput.value.trim();
    if (!url) {
        alert('请输入图片URL');
        return;
    }

    const container = document.getElementById('message-container');
    if (!container) return;

    container.style.backgroundColor = '#f8fafc';
    container.style.backgroundImage = 'url(' + url + ')';
    container.style.backgroundSize = 'cover';
    container.style.backgroundPosition = 'center';
    container.classList.remove('bg-dark-mode');

    // 保存到 localStorage
    localStorage.setItem('chat_bg_url', url);
    localStorage.removeItem('chat_bg_theme');

    closeBgMenu();
    console.log('自定义背景已应用');
}

/**
 * 读取并应用保存的背景设置
 */
function applySavedChatBg() {
    const savedUrl = localStorage.getItem('chat_bg_url');
    if (savedUrl) {
        const container = document.getElementById('message-container');
        if (container) {
            container.style.backgroundColor = '#f8fafc';
            container.style.backgroundImage = 'url(' + savedUrl + ')';
            container.style.backgroundSize = 'cover';
            container.style.backgroundPosition = 'center';
        }
        return;
    }

    const savedTheme = localStorage.getItem('chat_bg_theme');
    if (savedTheme) {
        switchChatBg(savedTheme);
    }
}

/**
 * 切换背景菜单显示
 */
function toggleBgMenu() {
    const menu = document.getElementById('bg-menu');
    menu.classList.toggle('hidden');
}

/**
 * 关闭背景菜单
 */
function closeBgMenu() {
    const menu = document.getElementById('bg-menu');
    if (menu) menu.classList.add('hidden');
}

// 点击外部关闭背景菜单
document.addEventListener('click', function(e) {
    const menu = document.getElementById('bg-menu');
    if (!menu) return;
    const btn = e.target.closest('button');
    if (btn && btn.textContent.includes('背景风格')) return;
    if (!menu.contains(e.target)) {
        menu.classList.add('hidden');
    }
});

// ==================== 框选群发功能 ====================

/**
 * 切换群发模式
 */
function toggleMassMsgMode() {
    massMsgMode = !massMsgMode;
    const statusEl = document.getElementById('mass-msg-status');
    const barEl = document.getElementById('mass-msg-bar');
    const toggleEl = document.getElementById('mass-msg-toggle');

    if (massMsgMode) {
        statusEl.textContent = '开启';
        statusEl.className = 'text-xs px-2 py-0.5 rounded-full bg-indigo-600 text-white';
        toggleEl.classList.add('border-indigo-500/50');
        barEl.classList.remove('hidden');
    } else {
        statusEl.textContent = '关闭';
        statusEl.className = 'text-xs px-2 py-0.5 rounded-full bg-slate-700 text-slate-500';
        toggleEl.classList.remove('border-indigo-500/50');
        barEl.classList.add('hidden');
        massSelectedUsers.clear();
        updateMassSelectedCount();
    }

    // 重新渲染用户列表以显示/隐藏 checkbox
    updateOnlineUsers(onlineUsers.concat([currentUsername]));
    console.log('群发模式:', massMsgMode ? '开启' : '关闭');
}

/**
 * 全选/取消全选
 */
function selectAllUsers() {
    const allSelected = massSelectedUsers.size === onlineUsers.length;
    if (allSelected) {
        massSelectedUsers.clear();
    } else {
        onlineUsers.forEach(u => massSelectedUsers.add(u));
    }
    updateOnlineUsers(onlineUsers.concat([currentUsername]));
    updateMassSelectedCount();
}

/**
 * 更新已选人数
 */
function updateMassSelectedCount() {
    const countEl = document.getElementById('mass-selected-count');
    if (countEl) countEl.textContent = massSelectedUsers.size;
}

/**
 * 切换用户的群发选中状态
 */
function toggleMassUser(username) {
    if (massSelectedUsers.has(username)) {
        massSelectedUsers.delete(username);
    } else {
        massSelectedUsers.add(username);
    }
    updateMassSelectedCount();

    // 更新 checkbox 视觉状态
    const cb = document.getElementById('mass-cb-' + username);
    if (cb) {
        if (massSelectedUsers.has(username)) {
            cb.classList.add('bg-indigo-600', 'border-indigo-600');
            cb.classList.remove('border-slate-600');
            cb.innerHTML = '<svg class="w-3 h-3 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="3" d="M5 13l4 4L19 7"></path></svg>';
        } else {
            cb.classList.remove('bg-indigo-600', 'border-indigo-600');
            cb.classList.add('border-slate-600');
            cb.innerHTML = '';
        }
    }
}

/**
 * 打开群发消息弹窗
 */
function sendMassMessage() {
    if (massSelectedUsers.size === 0) {
        alert('请先选择要群发的用户');
        return;
    }

    const modal = document.getElementById('mass-msg-modal');
    const recipientsEl = document.getElementById('mass-recipients');
    const contentInput = document.getElementById('mass-msg-content');

    // 渲染已选用户标签
    recipientsEl.innerHTML = '';
    massSelectedUsers.forEach(username => {
        const tag = document.createElement('span');
        tag.className = 'inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-indigo-100 text-indigo-700';
        tag.textContent = username;
        recipientsEl.appendChild(tag);
    });

    contentInput.value = '';
    modal.style.display = 'flex';
}

/**
 * 关闭群发弹窗
 */
function closeMassMsgModal() {
    document.getElementById('mass-msg-modal').style.display = 'none';
}

/**
 * 确认群发
 */
function confirmMassSend() {
    const content = document.getElementById('mass-msg-content').value.trim();
    if (!content) {
        alert('请输入消息内容');
        return;
    }

    if (!ws || ws.readyState !== WebSocket.OPEN) {
        alert('未连接到服务器');
        return;
    }

    const message = {
        type: 'MASS_MSG',
        senderUsername: currentUsername,
        toUsers: Array.from(massSelectedUsers),
        content: content,
        timestamp: Date.now()
    };

    ws.send(JSON.stringify(message));
    closeMassMsgModal();

    // 群发后清除选中状态
    massSelectedUsers.clear();
    updateMassSelectedCount();
    updateOnlineUsers(onlineUsers.concat([currentUsername]));

    console.log('群发消息已发送给', message.toUsers.length, '个用户');
}

// ==================== 登录/注册模块 ====================

function switchTab(tab) {
    const loginTab = document.getElementById('loginTab');
    const registerTab = document.getElementById('registerTab');
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');

    if (tab === 'login') {
        loginTab.classList.add('bg-indigo-600', 'text-white', 'shadow-sm');
        loginTab.classList.remove('text-slate-400');
        registerTab.classList.remove('bg-indigo-600', 'text-white', 'shadow-sm');
        registerTab.classList.add('text-slate-400');
        loginForm.style.display = 'block';
        registerForm.style.display = 'none';
    } else {
        registerTab.classList.add('bg-indigo-600', 'text-white', 'shadow-sm');
        registerTab.classList.remove('text-slate-400');
        loginTab.classList.remove('bg-indigo-600', 'text-white', 'shadow-sm');
        loginTab.classList.add('text-slate-400');
        loginForm.style.display = 'none';
        registerForm.style.display = 'block';
    }
    document.getElementById('loginMessage').style.display = 'none';
}

function quickLogin(username, password) {
    document.getElementById('loginUsername').value = username;
    document.getElementById('loginPassword').value = password;
    handleLogin();
}

async function handleLogin() {
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value.trim();

    if (!username || !password) {
        showMessage('请输入用户名和密码', 'error');
        return;
    }

    showLoading(true);

    try {
        const response = await fetch('/api/user/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });

        const result = await response.json();

        if (result.success) {
            currentUsername = username;
            showMessage('登录成功！', 'success');

            localStorage.setItem('chat_username', username);
            localStorage.setItem('chat_role', result.role || 'user');
            document.cookie = 'chat_username=' + encodeURIComponent(username) + '; path=/; SameSite=Lax';
            document.cookie = 'chat_role=' + encodeURIComponent(result.role || 'user') + '; path=/; SameSite=Lax';

            setTimeout(() => {
                enterApp(username, result.role);
            }, 500);
        } else {
            showMessage(result.message || '登录失败', 'error');
        }
    } catch (error) {
        console.error('登录错误:', error);
        // 后端未启动时的本地回退
        const localUsers = {
            admin: { password: '123456', nickname: '系统管理员', role: 'admin' },
            student1: { password: '123456', nickname: '张三', role: 'user' },
            student2: { password: '123456', nickname: '李四', role: 'user' },
            student3: { password: '123456', nickname: '王五', role: 'user' },
            teacher1: { password: '123456', nickname: '刘老师', role: 'user' }
        };
        const localUser = localUsers[username];
        if (localUser && localUser.password === password) {
            currentUsername = username;
            showMessage('登录成功（离线模式）', 'success');
            setTimeout(() => {
                enterApp(username, localUser.role);
            }, 500);
        } else {
            showMessage('网络错误，请稍后重试', 'error');
        }
    } finally {
        showLoading(false);
    }
}

/**
 * 进入主应用（登录成功后的统一入口）
 */
function enterApp(username, role) {
    document.getElementById('login-overlay').style.display = 'none';
    document.getElementById('app-wrapper').style.display = 'flex';
    document.getElementById('current-username').textContent = username;
    document.getElementById('current-user-avatar').textContent = username.charAt(0).toUpperCase();

    isAdmin = (role === 'admin');
    document.getElementById('current-user-role').textContent = isAdmin ? '管理员' : '普通用户';

    if (isAdmin) {
        document.getElementById('admin-toggle-btn').style.display = 'inline-block';
        document.getElementById('admin-tab').style.display = 'flex';
        console.log('检测到管理员账号，角色:', role);
    }

    connectWebSocket(username);
}

async function handleRegister() {
    const username = document.getElementById('registerUsername').value.trim();
    const password = document.getElementById('registerPassword').value.trim();
    const nickname = document.getElementById('registerNickname').value.trim();
    const email = document.getElementById('registerEmail').value.trim();

    if (!username || !password) {
        showMessage('用户名和密码不能为空', 'error');
        return;
    }

    showLoading(true);

    try {
        const response = await fetch('/api/user/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password, nickname: nickname || username, email })
        });

        const result = await response.json();

        if (result.success) {
            showMessage('注册成功！请登录', 'success');
            setTimeout(() => {
                switchTab('login');
                document.getElementById('loginUsername').value = username;
            }, 1000);
        } else {
            showMessage(result.message || '注册失败', 'error');
        }
    } catch (error) {
        console.error('注册错误:', error);
        showMessage('网络错误，请稍后重试', 'error');
    } finally {
        showLoading(false);
    }
}

function handleLogout() {
    if (confirm('确定要退出登录吗？')) {
        if (ws) ws.close();

        document.getElementById('login-overlay').style.display = 'flex';
        document.getElementById('app-wrapper').style.display = 'none';
        document.getElementById('message-container').innerHTML = '';

        currentUsername = '';
        currentChatType = 'group';
        currentPrivateUser = null;
        isAdmin = false;
        massMsgMode = false;
        massSelectedUsers.clear();

        localStorage.removeItem('chat_username');
        localStorage.removeItem('chat_role');
        document.cookie = 'chat_username=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT';
        document.cookie = 'chat_role=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT';
    }
}

function showMessage(message, type) {
    const messageEl = document.getElementById('loginMessage');
    messageEl.textContent = message;
    messageEl.className = 'message ' + type;
    messageEl.style.display = 'block';
    setTimeout(() => { messageEl.style.display = 'none'; }, 3000);
}

// ==================== WebSocket 通信模块 ====================

function connectWebSocket(username) {
    const wsProtocol = window.location.protocol === 'https:' ? 'wss://' : 'ws://';
    const wsUrl = wsProtocol + window.location.host + '/ws-chat?username=' + encodeURIComponent(username);
    console.log('正在连接 WebSocket:', wsUrl);

    ws = new WebSocket(wsUrl);

    ws.onopen = function() {
        console.log('WebSocket 连接成功');
        const dot = document.getElementById('connDot');
        if (dot) {
            dot.classList.remove('bg-red-500');
            dot.classList.add('bg-green-500', 'animate-pulse');
        }
        appendSystemMessage('已连接到服务器');
    };

    ws.onmessage = function(event) {
        try {
            const message = JSON.parse(event.data);
            handleIncomingMessage(message);
        } catch (error) {
            console.error('解析消息失败:', error);
        }
    };

    ws.onerror = function(error) {
        console.error('WebSocket 错误:', error);
        appendSystemMessage('连接错误');
    };

    ws.onclose = function() {
        console.log('WebSocket 连接关闭');
        const dot = document.getElementById('connDot');
        if (dot) {
            dot.classList.remove('bg-green-500', 'animate-pulse');
            dot.classList.add('bg-red-500');
        }
        appendSystemMessage('与服务器断开连接');
    };
}

function handleIncomingMessage(message) {
    const type = message.type;

    switch (type) {
        case 'ONLINE_LIST':
            try {
                updateOnlineUsers(JSON.parse(message.content));
            } catch(e) {
                console.error('解析在线列表失败:', e);
            }
            break;

        case 'P2P':
            if (message.senderUsername === currentUsername ||
                message.receiverUsername === currentUsername) {
                if (currentChatType === 'private') {
                    if (message.senderUsername === currentPrivateUser ||
                        message.receiverUsername === currentPrivateUser) {
                        displayMessage(message);
                    }
                } else if (currentChatType === 'group') {
                    // 群发消息在群聊模式下也显示
                    displayMessage(message);
                }
            }
            break;

        case 'GROUP':
            if (currentChatType === 'group') {
                displayMessage(message);
            }
            break;

        case 'ANNOUNCEMENT':
            displayAnnouncement(message);
            break;

        case 'KICKED':
            alert('⚠️ ' + (message.content || '你已被管理员踢出聊天室'));
            handleLogout();
            break;

        case 'MUTED':
            appendSystemMessage('🔇 ' + (message.content || '你已被禁言'));
            break;

        case 'ADMIN_RESULT':
            appendSystemMessage('✅ [管理] ' + message.content);
            break;

        case 'ERROR':
            appendSystemMessage('❌ ' + message.content);
            break;

        default:
            console.log('未知消息类型:', type);
    }
}

// ==================== 消息发送模块 ====================

function sendMessage() {
    const input = document.getElementById('message-input');
    const content = input.value.trim();

    if (!content) return;

    if (!ws || ws.readyState !== WebSocket.OPEN) {
        alert('未连接到服务器');
        return;
    }

    if (currentChatType === 'private' && !currentPrivateUser) {
        alert('请先选择私聊对象');
        return;
    }

    const message = {
        type: currentChatType === 'group' ? 'GROUP' : 'P2P',
        senderUsername: currentUsername,
        receiverUsername: currentChatType === 'private' ? currentPrivateUser : null,
        content: content,
        timestamp: Date.now()
    };

    ws.send(JSON.stringify(message));
    input.value = '';
}

function handleKeyPress(event) {
    if (event.key === 'Enter') {
        sendMessage();
    }
}

// ==================== 视图模块 ====================

function updateOnlineUsers(users) {
    const userNames = users.map(u => typeof u === 'object' ? u.username : u);
    onlineUsers = userNames.filter(u => u !== currentUsername);

    const listEl = document.getElementById('user-list-container');
    const countEl = document.getElementById('online-count');

    countEl.textContent = userNames.length;

    // 清空列表
    while (listEl.firstChild) {
        listEl.removeChild(listEl.firstChild);
    }

    // 分离客服和普通用户
    const serviceUser = userNames.filter(u => u === 'customer_service');
    const normalUsers = userNames.filter(u => u !== currentUsername && u !== 'customer_service');

    // 显示客服
    serviceUser.forEach(user => {
        const userItem = createUserCard(user, '💼', '在线客服', '随时为您服务', true);
        listEl.appendChild(userItem);
    });

    // 显示普通在线用户
    normalUsers.forEach(user => {
        const initial = user.charAt(0).toUpperCase();
        const userItem = createUserCard(user, initial, user, '在线', false);
        listEl.appendChild(userItem);
    });
}

/**
 * 创建用户卡片（统一封装，支持群发模式 checkbox）
 */
function createUserCard(username, avatarContent, displayName, statusText, isService) {
    const userItem = document.createElement('div');
    userItem.className = 'user-item' + (isService ? ' service-user' : '') + (currentPrivateUser === username ? ' active' : '');

    // 群发模式下的 checkbox
    if (massMsgMode && !isService && username !== currentUsername) {
        const checkbox = document.createElement('div');
        checkbox.id = 'mass-cb-' + username;
        checkbox.className = 'w-4 h-4 rounded border-2 flex items-center justify-center cursor-pointer transition-all shrink-0 ' +
            (massSelectedUsers.has(username) ? 'bg-indigo-600 border-indigo-600' : 'border-slate-600');
        if (massSelectedUsers.has(username)) {
            checkbox.innerHTML = '<svg class="w-3 h-3 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="3" d="M5 13l4 4L19 7"></path></svg>';
        }
        checkbox.onclick = function(e) {
            e.stopPropagation();
            toggleMassUser(username);
        };
        userItem.appendChild(checkbox);
    }

    // 头像
    const avatar = document.createElement('div');
    avatar.className = 'user-avatar';
    if (isService) {
        avatar.textContent = '💼';
    } else {
        avatar.textContent = avatarContent;
        avatar.setAttribute('data-initial', avatarContent);
    }

    // 信息区
    const infoDiv = document.createElement('div');
    infoDiv.className = 'user-info-text';

    const nameEl = document.createElement('div');
    nameEl.className = 'user-name';
    nameEl.textContent = displayName;

    const statusEl = document.createElement('div');
    statusEl.className = 'user-status';
    statusEl.textContent = statusText;

    infoDiv.appendChild(nameEl);
    infoDiv.appendChild(statusEl);
    userItem.appendChild(avatar);
    userItem.appendChild(infoDiv);

    userItem.onclick = function() { startPrivateChat(username); };

    return userItem;
}

function switchChatType(type) {
    if (type === 'private' && !currentPrivateUser) {
        alert('请先从左侧选择私聊对象');
        return;
    }

    currentChatType = type;

    const groupTab = document.getElementById('tab-public');
    const privateTab = document.getElementById('tab-private');
    const chatTitleEl = document.getElementById('chat-title');

    if (type === 'group') {
        groupTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg bg-indigo-600 text-white font-medium text-sm transition-all shadow-sm';
        privateTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-slate-200 text-sm transition-all';
        chatTitleEl.textContent = '公共聊天室';
        document.getElementById('message-container').innerHTML = '';
        loadGroupChatHistory();
    } else {
        privateTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg bg-indigo-600 text-white font-medium text-sm transition-all shadow-sm';
        groupTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-slate-200 text-sm transition-all';
        if (currentPrivateUser) {
            chatTitleEl.textContent = '与 ' + currentPrivateUser + ' 的私聊';
            document.getElementById('message-container').innerHTML = '';
            loadPrivateChatHistory();
        }
    }
}

function startPrivateChat(username) {
    currentPrivateUser = username;
    currentChatType = 'private';

    const privateTab = document.getElementById('tab-private');
    const groupTab = document.getElementById('tab-public');
    const chatTitleEl = document.getElementById('chat-title');

    privateTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg bg-indigo-600 text-white font-medium text-sm transition-all shadow-sm';
    groupTab.className = 'w-full flex items-center space-x-3 px-3 py-2.5 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-slate-200 text-sm transition-all';

    document.getElementById('private-chat-user').textContent = '（' + username + '）';
    chatTitleEl.textContent = '与 ' + username + ' 的私聊';

    updateOnlineUsers(onlineUsers.concat([currentUsername]));
    loadPrivateChatHistory(false);
}

// ==================== 消息渲染模块 ====================

/**
 * 显示消息气泡（安全渲染，使用 textContent 防 XSS）
 */
function displayMessage(message) {
    const messageArea = document.getElementById('message-container');
    const isOwn = message.senderUsername === currentUsername;

    const bubble = document.createElement('div');
    bubble.className = 'message-bubble' + (isOwn ? ' own' : '');

    // Mini avatar
    const avatar = document.createElement('div');
    avatar.className = 'msg-avatar';
    const initial = (message.senderUsername || '?').charAt(0).toUpperCase();
    avatar.textContent = initial;

    const contentDiv = document.createElement('div');
    contentDiv.className = 'message-content';

    // Sender name (others only)
    if (!isOwn) {
        const senderDiv = document.createElement('div');
        senderDiv.className = 'message-sender';
        senderDiv.textContent = message.senderUsername || '';
        contentDiv.appendChild(senderDiv);
    }

    // Content
    if (message.fileUrl) {
        const fileLink = document.createElement('a');
        fileLink.className = 'message-file';
        fileLink.href = message.fileUrl;
        fileLink.target = '_blank';
        fileLink.download = '';
        fileLink.textContent = '📎 ' + (message.content || '文件');
        contentDiv.appendChild(fileLink);
    } else {
        const textDiv = document.createElement('div');
        textDiv.className = 'message-text';
        textDiv.textContent = message.content || '';
        contentDiv.appendChild(textDiv);
    }

    // Time
    const timeDiv = document.createElement('div');
    timeDiv.className = 'message-time';
    timeDiv.textContent = new Date(message.timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
    contentDiv.appendChild(timeDiv);

    bubble.appendChild(avatar);
    bubble.appendChild(contentDiv);
    messageArea.appendChild(bubble);
    messageArea.scrollTop = messageArea.scrollHeight;
}

function appendSystemMessage(content) {
    const messageArea = document.getElementById('message-container');
    const systemMsg = document.createElement('div');
    systemMsg.className = 'system-msg';
    systemMsg.textContent = content;
    messageArea.appendChild(systemMsg);
    messageArea.scrollTop = messageArea.scrollHeight;
}

function displayAnnouncement(message) {
    const messageArea = document.getElementById('message-container');

    const announcement = document.createElement('div');
    announcement.className = 'announcement-bubble';

    const tag = document.createElement('div');
    tag.className = 'announcement-tag';
    tag.textContent = '📢 系统公告';

    const content = document.createElement('div');
    content.className = 'announcement-content';
    content.textContent = message.content || '';

    const time = document.createElement('div');
    time.className = 'announcement-time';
    time.textContent = new Date(message.timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });

    announcement.appendChild(tag);
    announcement.appendChild(content);
    announcement.appendChild(time);

    messageArea.insertBefore(announcement, messageArea.firstChild);

    if (Notification && Notification.permission === 'granted') {
        new Notification('📢 系统公告', { body: message.content });
    }
}

// ==================== 文件传输模块 ====================

function handleFileSelect() {
    const fileInput = document.getElementById('file-input');
    const file = fileInput.files[0];

    if (!file) {
        alert('请先选择文件');
        return;
    }

    if (file.size > 100 * 1024 * 1024) {
        alert('文件大小不能超过 100MB');
        return;
    }

    uploadFile(file);
}

async function uploadFile(file) {
    if (currentChatType === 'private' && !currentPrivateUser) {
        alert('请先从左侧选择私聊用户');
        return;
    }

    showLoading(true);

    const formData = new FormData();
    formData.append('file', file);
    formData.append('senderUsername', currentUsername);

    if (currentChatType === 'private' && currentPrivateUser) {
        formData.append('receiverUsername', currentPrivateUser);
    }

    try {
        const response = await fetch('/api/file/upload', {
            method: 'POST',
            body: formData
        });

        const result = await response.json();

        if (result.success) {
            const message = {
                type: currentChatType === 'group' ? 'GROUP' : 'P2P',
                senderUsername: currentUsername,
                receiverUsername: currentChatType === 'private' ? currentPrivateUser : null,
                content: file.name,
                fileUrl: result.downloadUrl,
                timestamp: Date.now()
            };

            if (ws && ws.readyState === WebSocket.OPEN) {
                ws.send(JSON.stringify(message));
            }

            document.getElementById('file-input').value = '';
            showMessage('文件上传成功', 'success');
        } else {
            alert('文件上传失败: ' + result.message);
        }
    } catch (error) {
        console.error('上传文件错误:', error);
        alert('文件上传失败，请稍后重试');
    } finally {
        showLoading(false);
    }
}

// ==================== 历史记录模块 ====================

async function loadHistory() {
    if (currentChatType === 'group') {
        loadGroupChatHistory(true);
    } else if (currentChatType === 'private') {
        loadPrivateChatHistory(true);
    }
}

async function loadGroupChatHistory(showModal = false) {
    showLoading(true);
    try {
        const response = await fetch('/api/message/group?limit=50');
        const result = await response.json();

        if (result.success) {
            if (showModal) {
                displayHistoryModal(result.messages, 'group');
            } else {
                displayHistoryInArea(result.messages);
            }
        } else {
            if (showModal) alert('获取历史记录失败');
        }
    } catch (error) {
        console.error('获取群聊历史记录错误:', error);
        if (showModal) alert('获取历史记录失败，请稍后重试');
    } finally {
        showLoading(false);
    }
}

async function loadPrivateChatHistory(showModal = false) {
    if (!currentPrivateUser) {
        if (showModal) alert('请先选择私聊对象');
        return;
    }

    showLoading(true);
    try {
        const currentUserResponse = await fetch('/api/user/' + currentUsername);
        const currentUserData = await currentUserResponse.json();

        if (!currentUserData.success) {
            if (showModal) alert('获取用户信息失败');
            return;
        }

        const targetUserResponse = await fetch('/api/user/' + currentPrivateUser);
        const targetUserData = await targetUserResponse.json();

        if (!targetUserData.success) {
            if (showModal) alert('获取用户信息失败');
            return;
        }

        const senderId = currentUserData.user.id;
        const receiverId = targetUserData.user.id;

        const response = await fetch('/api/message/history/' + senderId + '/' + receiverId);
        const result = await response.json();

        if (result.success) {
            if (showModal) {
                displayHistoryModal(result.messages, 'private');
            } else {
                displayHistoryInArea(result.messages);
            }
        } else {
            if (showModal) alert('获取历史记录失败');
        }
    } catch (error) {
        console.error('获取私聊历史记录错误:', error);
        if (showModal) alert('获取历史记录失败，请稍后重试');
    } finally {
        showLoading(false);
    }
}

function displayHistoryInArea(messages) {
    const messageArea = document.getElementById('message-container');
    messageArea.innerHTML = '';

    if (!messages || messages.length === 0) {
        const noMsgEl = document.createElement('div');
        noMsgEl.style.textAlign = 'center';
        noMsgEl.style.color = '#999';
        noMsgEl.style.marginTop = '20px';
        noMsgEl.textContent = '暂无历史记录';
        messageArea.appendChild(noMsgEl);
        return;
    }

    messages.forEach(msg => {
        displayMessage({
            senderUsername: msg.senderUsername,
            content: msg.content,
            fileUrl: msg.fileUrl,
            timestamp: new Date(msg.sendTime).getTime()
        });
    });
}

function displayHistoryModal(messages, type) {
    const historyContent = document.getElementById('history-content');

    if (!messages || messages.length === 0) {
        const emptyMsg = document.createElement('p');
        emptyMsg.style.textAlign = 'center';
        emptyMsg.style.color = '#999';
        emptyMsg.textContent = '暂无历史记录';
        historyContent.innerHTML = '';
        historyContent.appendChild(emptyMsg);
    } else {
        historyContent.innerHTML = '';

        messages.forEach(msg => {
            const msgEl = document.createElement('div');
            msgEl.className = 'message-bubble';
            msgEl.style.marginBottom = '15px';

            const contentDiv = document.createElement('div');
            contentDiv.className = 'message-content';

            const senderDiv = document.createElement('div');
            senderDiv.className = 'message-sender';
            senderDiv.textContent = '发送者: ' + (msg.senderUsername || '未知');
            contentDiv.appendChild(senderDiv);

            const textDiv = document.createElement('div');
            textDiv.className = 'message-text';
            textDiv.textContent = msg.content || '';
            contentDiv.appendChild(textDiv);

            const timeDiv = document.createElement('div');
            timeDiv.className = 'message-time';
            timeDiv.textContent = new Date(msg.sendTime).toLocaleString('zh-CN');
            contentDiv.appendChild(timeDiv);

            msgEl.appendChild(contentDiv);
            historyContent.appendChild(msgEl);
        });
    }

    document.getElementById('history-modal').style.display = 'flex';
}

function closeHistoryModal() {
    document.getElementById('history-modal').style.display = 'none';
}

// ==================== 工具函数 ====================

function showLoading(show) {
    document.getElementById('loading-overlay').style.display = show ? 'flex' : 'none';
}

window.onclick = function(event) {
    const modal = document.getElementById('history-modal');
    if (event.target === modal) closeHistoryModal();

    const massModal = document.getElementById('mass-msg-modal');
    if (event.target === massModal) closeMassMsgModal();
};

// ==================== 管理员功能模块 ====================

function switchView(view) {
    if (view === 'admin' && !isAdmin) {
        alert('您没有管理员权限');
        return;
    }
    currentView = view;

    document.getElementById('chat-view').style.display = view === 'chat' ? 'flex' : 'none';
    document.getElementById('admin-view').style.display = view === 'admin' ? 'flex' : 'none';

    const adminTab = document.getElementById('admin-tab');

    if (view === 'admin') {
        adminTab.classList.add('bg-slate-800');
        refreshStatistics();
        loadUsersList();
    } else {
        adminTab.classList.remove('bg-slate-800');
    }

    console.log('切换视图至:', view);
}

function openAdminPanel() {
    if (!isAdmin) {
        alert('您没有管理员权限');
        return;
    }
    switchView('admin');
}

async function refreshStatistics() {
    try {
        const response = await fetch('/api/user/admin/statistics', {
            headers: { 'X-Admin-User': currentUsername }
        });
        const result = await response.json();

        if (result.success) {
            document.getElementById('total-users-count').textContent = result.totalUsers;
            document.getElementById('online-users-count').textContent = result.onlineUsers;
            document.getElementById('enabled-users-count').textContent = result.enabledUsers;
            document.getElementById('disabled-users-count').textContent = result.disabledUsers;
        }
    } catch (error) {
        console.error('刷新统计失败:', error);
    }
}

async function loadUsersList() {
    try {
        const response = await fetch('/api/user/admin/users-list', {
            headers: { 'X-Admin-User': currentUsername }
        });
        const result = await response.json();

        if (result.success) {
            displayUsersList(result.users);
        }
    } catch (error) {
        console.error('加载用户列表失败:', error);
    }
}

function displayUsersList(users) {
    const tbody = document.getElementById('users-table-body');
    tbody.innerHTML = '';

    users.forEach(user => {
        const row = document.createElement('tr');
        row.className = 'hover:bg-slate-50 transition-colors';

        const tdId = document.createElement('td');
        tdId.className = 'px-6 py-3 text-slate-600';
        tdId.textContent = user.id;
        row.appendChild(tdId);

        const tdUsername = document.createElement('td');
        tdUsername.className = 'px-6 py-3 font-medium text-slate-800';
        tdUsername.textContent = user.username;
        row.appendChild(tdUsername);

        const tdNickname = document.createElement('td');
        tdNickname.className = 'px-6 py-3 text-slate-600';
        tdNickname.textContent = user.nickname || '-';
        row.appendChild(tdNickname);

        const tdEmail = document.createElement('td');
        tdEmail.className = 'px-6 py-3 text-slate-600';
        tdEmail.textContent = user.email || '-';
        row.appendChild(tdEmail);

        const tdStatus = document.createElement('td');
        tdStatus.className = 'px-6 py-3';
        const badge = document.createElement('span');
        badge.className = 'badge ' + (user.enabled === 1 ? 'enabled' : 'disabled');
        badge.textContent = user.enabled === 1 ? '✓ 启用' : '✗ 禁用';
        tdStatus.appendChild(badge);
        row.appendChild(tdStatus);

        const tdAction = document.createElement('td');
        tdAction.className = 'px-6 py-3';
        const btn = document.createElement('button');
        btn.className = 'btn-small ' + (user.enabled === 1 ? 'btn-danger' : 'btn-success');
        btn.textContent = user.enabled === 1 ? '禁用' : '启用';
        btn.onclick = function() {
            if (user.enabled === 1) {
                disableUser(user.id, user.username);
            } else {
                enableUser(user.id, user.username);
            }
        };
        tdAction.appendChild(btn);
        row.appendChild(tdAction);

        tbody.appendChild(row);
    });
}

async function disableUser(userId, username) {
    if (!confirm('确定要禁用用户 ' + username + ' 吗？')) return;

    try {
        const response = await fetch('/api/user/admin/disable/' + userId, {
            method: 'POST',
            headers: { 'X-Admin-User': currentUsername }
        });
        const result = await response.json();

        if (result.success) {
            alert('用户已禁用');
            loadUsersList();
            refreshStatistics();
        } else {
            alert('禁用失败: ' + result.message);
        }
    } catch (error) {
        console.error('禁用用户失败:', error);
        alert('禁用用户失败，请稍后重试');
    }
}

async function enableUser(userId, username) {
    if (!confirm('确定要启用用户 ' + username + ' 吗？')) return;

    try {
        const response = await fetch('/api/user/admin/enable/' + userId, {
            method: 'POST',
            headers: { 'X-Admin-User': currentUsername }
        });
        const result = await response.json();

        if (result.success) {
            alert('用户已启用');
            loadUsersList();
            refreshStatistics();
        } else {
            alert('启用失败: ' + result.message);
        }
    } catch (error) {
        console.error('启用用户失败:', error);
        alert('启用用户失败，请稍后重试');
    }
}

// ==================== 日志 ====================
console.log('校园即时通信系统前端已加载 v2.0');
