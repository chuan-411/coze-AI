<template>
  <!--
    ============================================================
    应用根组件
    整个页面布局的骨架，包含：
      1. 固定顶部导航栏（显示 Logo、导航菜单、用户信息/登录按钮）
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
        <!--
          根据用户角色动态渲染菜单项：
            - 管理员（manager）：只显示“后台管理”
            - 商户（boss）：只显示“商家管理”
            - 普通用户：显示首页、搜索、AI助手、个人中心（登录后）
        -->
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
          <!-- 
            菜单结构说明：
              - 首页（/）：所有用户可见（包括未登录）
              - 搜索（/search）：所有用户可见（包括未登录）
              - AI助手（/chat）：所有用户可见（包括未登录），提供智能推荐和问答功能
              - 个人中心（/profile）：仅登录后可见，展示用户个人信息和历史记录
              
            注意：原代码中存在重复的 AI助手菜单项（第46行和第48行），
            第46行无条件显示，第48行仅登录后显示，导致登录后出现两个 AI助手。
            此处已删除重复项，保留一个 AI助手菜单项，所有用户均可访问。
          -->
          <template v-else>
            <!-- 首页：所有用户可见 -->
            <el-menu-item index="/">首页</el-menu-item>
            <!-- 搜索：所有用户可见，用于搜索餐厅 -->
            <el-menu-item index="/search">搜索</el-menu-item>
            <!-- AI助手：所有用户可见，提供智能美食推荐和问答功能 -->
            <el-menu-item index="/chat">AI助手</el-menu-item>
            <!-- 个人中心：仅登录后可见 -->
            <el-menu-item index="/profile" v-if="isLoggedIn">个人中心</el-menu-item>
          </template>
        </el-menu>
        <!-- 右侧用户操作区域 -->
        <div class="user-section">
          <!-- 已登录：显示头像、用户名、退出按钮 -->
          <template v-if="isLoggedIn">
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
        <!-- 路由视图，当前页面内容由 Vue Router 渲染 -->
        <router-view />
      </el-main>
    </el-container>

    <!-- ❌ 全局 AI 助手已删除 -->
  </div>
</template>

<script setup>
// ============================================================
// 组合式 API（Composition API）脚本部分
// ============================================================
import { ref, computed, onMounted, onUnmounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ElMessage } from "element-plus";
// 获取路由实例和当前路由对象
const router = useRouter();
const route = useRoute();
/**
 * 当前登录用户信息（从 localStorage 中读取）
 * 包含 id、username、role、avatar 等字段
 * 初始为 null，表示未加载或未登录
 */
const user = ref(null);
// ============================================================
// 计算属性（基于 user 或其他状态派生）
// ============================================================

/**
 * 当前用户的角色（'manager' | 'boss' | 'user' | null）
 * 用于控制导航菜单显示和权限判断
 */
const userRole = computed(() => user.value?.role || null);
/**
 * 用户是否已登录
 * 通过 localStorage 中是否存在 token 判断
 */
const isLoggedIn = computed(() => !!localStorage.getItem("token"));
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
  if (userRole.value === 'manager') {
    router.push("/admin");
  } else if (userRole.value === 'boss') {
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
 * 1. 清除本地存储的 token 和 user 信息
 * 2. 清空响应式 user 对象
 * 3. 提示用户
 * 4. 跳转到登录页
 * 5. 延迟刷新页面，确保路由守卫重新生效
 */
const logout = () => {
  // 清除 Access Token
  localStorage.removeItem("token");
  // 清除 Refresh Token（新增）
  localStorage.removeItem("refreshToken");
  // 清除用户信息
  localStorage.removeItem("user");
  user.value = null;
  ElMessage.success("已退出");
  router.push("/login");
  // 延迟执行刷新，确保跳转完成
  setTimeout(() => {
    window.location.reload();
  }, 300);
};
// ============================================================
// 辅助函数
// ============================================================

/**
 * 从 localStorage 加载用户信息并解析为对象
 * 若解析失败（如 JSON 格式错误），user 保持原值（null 或旧值）
 */
const loadUser = () => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      user.value = JSON.parse(userStr);
    } catch {}
  }
};
/**
 * 用户信息更新事件处理函数（由其他组件触发）
 * 例如：登录成功后，子组件可通过 window.dispatchEvent 触发此事件，
 * 使 App 组件重新加载最新的用户信息
 */
const handleUserUpdated = () => {
  loadUser();
};
// ============================================================
// 生命周期钩子
// ============================================================

/**
 * 组件挂载时：
 * 1. 加载用户信息（从 localStorage）
 * 2. 监听自定义事件 'user-updated'，用于在其他组件更新用户信息后同步更新
 */
onMounted(() => {
  loadUser();
  window.addEventListener("user-updated", handleUserUpdated);
});
/**
 * 组件卸载前：
 * 移除事件监听，避免内存泄漏
 */
onUnmounted(() => {
  window.removeEventListener("user-updated", handleUserUpdated);
});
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
</style>
