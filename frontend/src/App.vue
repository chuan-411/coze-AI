<template>
  <!--
    ============================================================
    应用根组件
    整个页面布局的骨架，包含：
      1. 固定顶部导航栏（显示 Logo、导航菜单、消息中心、用户信息/登录按钮）
      2. 主内容区域（路由视图，即 router-view）
    ============================================================
  -->
  <div id="app">
    <el-container>
      <!-- 顶部导航栏（固定定位） -->
      <el-header class="app-header">
        <!-- 左侧 Logo 区域，点击可跳转至对应角色的首页 -->
        <div class="header-left">
          <span class="logo" @click="goHome">🍜 美食推荐</span>
        </div>
        <!-- 导航菜单（水平模式） -->
        <el-menu
          mode="horizontal"
          :default-active="activeMenu"
          @select="handleMenuSelect"
          background-color="#fff"
          text-color="#333"
          active-text-color="#e67e22"
          class="nav-menu"
        >
          <!-- 管理员菜单 -->
          <template v-if="userRole === 'manager'">
            <el-menu-item index="/admin">后台管理</el-menu-item>
          </template>
          <!-- 商户菜单 -->
          <template v-else-if="userRole === 'boss'">
            <el-menu-item index="/owner">商家管理</el-menu-item>
          </template>
          <!-- 普通用户（或者未登录）菜单 -->
          <template v-else>
            <el-menu-item index="/">首页</el-menu-item>
            <el-menu-item index="/search">搜索</el-menu-item>
            <el-menu-item index="/chat" v-if="isLoggedIn">AI助手</el-menu-item>
            <el-menu-item index="/profile" v-if="isLoggedIn">个人中心</el-menu-item>
          </template>
        </el-menu>
        <!-- 右侧用户操作区域 -->
        <div class="user-section">
          <!-- 已登录：显示消息中心、头像、用户名、退出按钮 -->
          <template v-if="isLoggedIn">
            <!-- 消息中心按钮 -->
            <div class="message-center" @click="toggleMessageDropdown">
              <el-icon class="message-icon"><Bell /></el-icon>
              <el-badge 
                v-if="unreadCount > 0" 
                :value="unreadCount > 99 ? '99+' : unreadCount" 
                :hidden="messageMute"
                class="message-badge"
              />
            </div>
            <!-- 消息中心下拉面板 -->
            <div v-if="showMessageDropdown" class="message-dropdown">
              <div class="dropdown-header">
                <span>消息中心</span>
                <div class="header-actions">
                  <el-button text size="small" @click.stop="markAllRead">标已读</el-button>
                  <el-button text size="small" type="danger" @click.stop="clearAllMessages">清空</el-button>
                  <el-switch 
                    v-model="messageMute" 
                    active-text="免打扰" 
                    inactive-text="接收" 
                    size="small"
                    @change="toggleMute"
                  />
                </div>
              </div>
              <div class="dropdown-content">
                <div v-if="messages.length === 0" class="empty-messages">
                  <el-icon class="empty-icon"><Message /></el-icon>
                  <p>暂无消息</p>
                </div>
                <div v-else class="message-list">
                  <div 
                    v-for="msg in messages" 
                    :key="msg.id" 
                    class="message-item"
                    :class="{ 'unread': !msg.read }"
                    @click="handleMessageClick(msg)"
                  >
                    <el-icon class="msg-icon" :class="msg.type"><component :is="getMsgIcon(msg.type)" /></el-icon>
                    <div class="msg-content">
                      <div class="msg-title">{{ msg.title }}</div>
                      <div class="msg-desc">{{ msg.content }}</div>
                      <div class="msg-time">{{ msg.time }}</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <el-avatar :size="32" :src="user?.avatar || ''" />
            <span class="username">{{ user?.username }}</span>
            <el-button text @click="logout">退出</el-button>
          </template>
          <!-- 未登录：显示登录按钮 -->
          <template v-else>
            <el-button type="primary" @click="goLogin">登录</el-button>
          </template>
        </div>
      </el-header>
      <!-- 主内容区域 -->
      <el-main>
        <router-view />
      </el-main>
    </el-container>
    
    <!-- 消息详情弹窗 -->
    <el-dialog 
      v-model="showMessageDetail" 
      :title="currentMessage?.title" 
      width="400px"
      class="message-detail-dialog"
    >
      <div class="message-detail-content">
        <el-icon class="detail-icon" :class="currentMessage?.type"><component :is="getMsgIcon(currentMessage?.type)" /></el-icon>
        <p class="detail-text">{{ currentMessage?.content }}</p>
        <p class="detail-time">{{ currentMessage?.time }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
// ============================================================
// 组合式 API（Composition API）脚本部分
// ============================================================
import { ref, computed, onMounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ElMessage, ElBadge } from "element-plus";
import { Bell, Message, ChatDotRound, Ticket, CircleCheck } from "@element-plus/icons-vue";
// 获取路由实例和当前路由对象
const router = useRouter();
const route = useRoute();
// ============================================================
// 响应式状态
// ============================================================

/**
 * 当前登录用户信息
 * 包含 id、username、role、avatar 等字段
 * 初始为 null，表示未加载或未登录
 * 从 localStorage 读取，刷新页面后保持登录状态
 */
const user = ref(null);

/**
 * 消息中心相关状态
 */
const showMessageDropdown = ref(false);
const messageMute = ref(false);
const messages = ref([]);

const getReadMessageIds = (username) => {
  const key = `read_messages_${username}`;
  const data = localStorage.getItem(key);
  return data ? JSON.parse(data) : [];
};

const saveReadMessageIds = (username, readIds) => {
  const key = `read_messages_${username}`;
  localStorage.setItem(key, JSON.stringify(readIds));
};

const generateMessages = (username) => {
  const readIds = getReadMessageIds(username);
  const userMessages = {
    "刘川川": [
      { id: 1, type: "reply", title: "商家回复", content: "达美乐披萨：感谢您的好评！我们会继续保持品质，期待您的再次光临！", time: "10分钟前", read: readIds.includes(1), relatedId: 3, restaurantName: "达美乐披萨" },
      { id: 2, type: "reply", title: "商家回复", content: "海底捞火锅：感谢您对海底捞的认可！我们会继续努力，让每位顾客都能感受到家的温暖。", time: "1小时前", read: readIds.includes(2), relatedId: 5, restaurantName: "海底捞火锅" },
      { id: 3, type: "reservation", title: "预约变更通知", content: "您在全聚德烤鸭的预约已被商家确认，用餐时间为明天12:00", time: "2小时前", read: readIds.includes(3), relatedId: 4, restaurantName: "全聚德烤鸭" },
      { id: 4, type: "promotion", title: "优惠推送", content: "新用户专享：满100减20优惠券已发放到您的账户", time: "5小时前", read: readIds.includes(4), relatedId: null },
      { id: 5, type: "reply", title: "商家回复", content: "粤味轩：感谢您的喜爱！粤味轩传承经典粤式风味，期待您常来品尝。", time: "昨天", read: readIds.includes(5), relatedId: 1, restaurantName: "粤味轩" },
    ],
    "testuser1": [
      { id: 1, type: "reply", title: "商家回复", content: "四季民福烤鸭店：感谢您的认可！四季民福坚持传承与创新，为您呈现最地道的北京味道。", time: "20分钟前", read: readIds.includes(1), relatedId: 6, restaurantName: "四季民福烤鸭店" },
      { id: 2, type: "reply", title: "商家回复", content: "川味观：感谢您的推荐！川味观坚持地道川味，让您在上海也能品尝到正宗川菜。", time: "3小时前", read: readIds.includes(2), relatedId: 10, restaurantName: "川味观" },
      { id: 3, type: "reservation", title: "预约变更通知", content: "您在潮汕牛肉火锅的预约已被商家确认，用餐时间为今晚19:00", time: "4小时前", read: readIds.includes(3), relatedId: 46, restaurantName: "潮汕牛肉火锅" },
      { id: 4, type: "promotion", title: "优惠推送", content: "会员专享：周三全场8折优惠", time: "昨天", read: readIds.includes(4), relatedId: null },
      { id: 5, type: "reply", title: "商家回复", content: "陶陶居：感谢您的评价！陶陶居始于1880年，传承百年匠心，只为呈现正宗粤菜。", time: "2天前", read: readIds.includes(5), relatedId: 17, restaurantName: "陶陶居" },
    ],
    "boss": [
      { id: 1, type: "reservation", title: "新预约通知", content: "用户刘川川预约了达美乐披萨，用餐时间为明天18:30", time: "5分钟前", read: readIds.includes(1), relatedId: 3, restaurantName: "达美乐披萨" },
      { id: 2, type: "reservation", title: "新预约通知", content: "用户testuser1预约了海底捞火锅，用餐时间为今晚19:00", time: "30分钟前", read: readIds.includes(2), relatedId: 5, restaurantName: "海底捞火锅" },
      { id: 3, type: "promotion", title: "优惠活动提醒", content: "您的店铺达美乐披萨本月优惠活动即将到期，请及时续期", time: "1小时前", read: readIds.includes(3), relatedId: null },
      { id: 4, type: "reply", title: "评论回复成功", content: "您已成功回复用户刘川川对达美乐披萨的评论", time: "2小时前", read: readIds.includes(4), relatedId: 3, restaurantName: "达美乐披萨" },
      { id: 5, type: "reservation", title: "预约取消通知", content: "用户testuser1取消了全聚德烤鸭的预约", time: "昨天", read: readIds.includes(5), relatedId: 4, restaurantName: "全聚德烤鸭" },
    ],
    "admin": [
      { id: 1, type: "promotion", title: "系统通知", content: "新餐厅「达美乐披萨」已成功入驻平台", time: "10分钟前", read: readIds.includes(1), relatedId: 3, restaurantName: "达美乐披萨" },
      { id: 2, type: "promotion", title: "系统通知", content: "本周新增5家餐厅入驻平台", time: "2小时前", read: readIds.includes(2), relatedId: null },
      { id: 3, type: "promotion", title: "系统通知", content: "用户刘川川提交了餐厅审核申请", time: "5小时前", read: readIds.includes(3), relatedId: null },
      { id: 4, type: "promotion", title: "系统通知", content: "平台本周订单量增长20%", time: "昨天", read: readIds.includes(4), relatedId: null },
    ],
  };
  return userMessages[username] || [
    { id: 1, type: "promotion", title: "欢迎来到美食推荐平台", content: "开始探索周边美食吧！", time: "刚刚", read: readIds.includes(1), relatedId: null },
  ];
};

/**
 * 未读消息数量
 */
const unreadCount = computed(() => messages.value.filter(m => !m.read).length);

/**
 * 消息详情弹窗相关状态
 */
const showMessageDetail = ref(false);
const currentMessage = ref(null);

/**
 * 获取消息图标
 */
const getMsgIcon = (type) => {
  const icons = {
    reservation: CircleCheck,
    reply: ChatDotRound,
    promotion: Ticket,
  };
  return icons[type] || Message;
};

/**
 * 处理消息点击
 */
const handleMessageClick = (msg) => {
  markRead(msg.id);
  showMessageDropdown.value = false;
  
  if (msg.type === 'reservation') {
    router.push('/profile');
  } else if (msg.type === 'reply') {
    if (msg.relatedId) {
      router.push(`/restaurant/${msg.relatedId}`);
    } else {
      router.push('/profile');
    }
  } else {
    currentMessage.value = msg;
    showMessageDetail.value = true;
  }
};

/**
 * 从 localStorage 加载用户信息
 */
const loadUserInfo = () => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      user.value = JSON.parse(userStr);
      messages.value = generateMessages(user.value.username);
    } catch (error) {
      console.error("解析用户信息失败:", error);
    }
  } else {
    user.value = null;
    messages.value = [];
  }
};

// 初始化时从 localStorage 加载用户信息
loadUserInfo();

// 监听路由变化，登录成功后路由跳转时同步用户信息
onMounted(() => {
  router.afterEach(() => {
    loadUserInfo();
  });
  // 点击页面其他地方关闭消息下拉
  document.addEventListener("click", (e) => {
    const target = e.target;
    if (!target.closest(".message-center") && !target.closest(".message-dropdown")) {
      showMessageDropdown.value = false;
    }
  });
});

/**
 * 当前用户的角色（'manager' | 'boss' | 'user' | null）
 * 用于控制导航菜单显示和权限判断
 */
const userRole = computed(() => user.value?.role || null);

/**
 * 用户是否已登录
 * 通过检查用户信息是否存在判断
 */
const isLoggedIn = computed(() => !!user.value);

/**
 * 当前激活的菜单项索引（即当前路由路径）
 * 用于高亮导航菜单中的对应项
 */
const activeMenu = computed(() => route.path);
// ============================================================
// 事件处理函数
// ============================================================

/**
 * 点击 Logo 跳转到对应角色的首页
 * - 管理员 → /admin
 * - 商户 → /owner
 * - 普通用户（含未登录）→ /
 */
const goHome = () => {
  if (userRole.value === "manager") {
    router.push("/admin");
  } else if (userRole.value === "boss") {
    router.push("/owner");
  } else {
    router.push("/");
  }
};

/**
 * 跳转到登录页
 */
const goLogin = () => router.push("/login");

/**
 * 导航菜单选中事件处理
 * @param {string} index - 被选中菜单项的索引（即路由路径）
 */
const handleMenuSelect = (index) => router.push(index);

/**
 * 退出登录
 */
const logout = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("refreshToken");
  localStorage.removeItem("user");
  user.value = null;
  ElMessage.success("已退出");
  router.push("/login");
  setTimeout(() => {
    window.location.reload();
  }, 300);
};

/**
 * 切换消息中心下拉显示
 */
const toggleMessageDropdown = () => {
  showMessageDropdown.value = !showMessageDropdown.value;
};

/**
 * 标记单条消息已读
 */
const markRead = (id) => {
  const msg = messages.value.find(m => m.id === id);
  if (msg && !msg.read) {
    msg.read = true;
    if (user.value) {
      const readIds = getReadMessageIds(user.value.username);
      if (!readIds.includes(id)) {
        readIds.push(id);
        saveReadMessageIds(user.value.username, readIds);
      }
    }
  }
};

/**
 * 标记所有消息已读
 */
const markAllRead = () => {
  messages.value.forEach(msg => {
    if (!msg.read) {
      msg.read = true;
    }
  });
  if (user.value) {
    const allIds = messages.value.map(m => m.id);
    saveReadMessageIds(user.value.username, allIds);
  }
  ElMessage.success("已全部标记为已读");
};

/**
 * 清空所有消息
 */
const clearAllMessages = () => {
  messages.value = [];
  ElMessage.success("消息已清空");
};

/**
 * 切换消息免打扰
 */
const toggleMute = () => {
  ElMessage.success(messageMute.value ? "已开启消息免打扰" : "已关闭消息免打扰");
};
</script>

<style scoped>
/* 顶部导航栏（固定定位） */
.app-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 999;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #eee;
  padding: 0 20px;
  height: 64px;
}
/* 左侧 Logo 样式 */
.header-left .logo {
  font-size: 22px;
  font-weight: 700;
  color: #e67e22;
  cursor: pointer;
}
/* 导航菜单容器 */
.nav-menu {
  flex: 1;
  border-bottom: none;
  margin-left: 30px;
}
/* 右侧用户操作区域（头像、用户名、按钮） */
.user-section {
  display: flex;
  align-items: center;
  gap: 12px;
}
/* 用户名文字样式 */
.username {
  font-size: 14px;
  color: #333;
}
/* 主内容区域顶部留出导航栏高度，防止被固定导航遮挡 */
:deep(.el-main) {
  padding-top: 64px;
}

/* 消息中心按钮 */
.message-center {
  position: relative;
  cursor: pointer;
  padding: 8px;
  border-radius: 50%;
  transition: background-color 0.2s;
}

.message-center:hover {
  background-color: #f5f5f5;
}

.message-icon {
  font-size: 20px;
  color: #666;
}

.message-badge {
  position: absolute;
  top: -2px;
  right: -2px;
}

/* 消息中心下拉面板 */
.message-dropdown {
  position: absolute;
  top: 56px;
  right: 20px;
  width: 400px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  z-index: 1000;
  overflow: hidden;
}

.dropdown-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  font-weight: 600;
  color: #333;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dropdown-content {
  max-height: 400px;
  overflow-y: auto;
}

.empty-messages {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
  color: #ddd;
}

.empty-messages p {
  margin: 0;
  font-size: 14px;
}

/* 消息列表 */
.message-list {
  padding: 8px;
}

.message-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.message-item:hover {
  background-color: #fafafa;
}

.message-item.unread {
  background-color: #fff9f0;
}

.msg-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.msg-icon.reservation {
  color: #27ae60;
}

.msg-icon.reply {
  color: #3498db;
}

.msg-icon.promotion {
  color: #e67e22;
}

.msg-content {
  flex: 1;
  min-width: 0;
}

.msg-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
}

.msg-desc {
  font-size: 13px;
  color: #666;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-time {
  font-size: 12px;
  color: #999;
}

/* 消息详情弹窗样式 */
.message-detail-dialog {
  .el-dialog__body {
    padding: 24px;
  }
}

.message-detail-content {
  text-align: center;
}

.detail-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.detail-icon.reservation {
  color: #27ae60;
}

.detail-icon.reply {
  color: #3498db;
}

.detail-icon.promotion {
  color: #e67e22;
}

.detail-text {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin-bottom: 16px;
}

.detail-time {
  font-size: 12px;
  color: #999;
}
</style>
