<template>
  <div id="app">
    <el-container>
      <el-header class="app-header">
        <div class="header-left">
          <span class="logo" @click="goHome">🍜 美食推荐</span>
        </div>
        <el-menu
          mode="horizontal"
          :default-active="activeMenu"
          @select="handleMenuSelect"
          background-color="#fff"
          text-color="#333"
          active-text-color="#e67e22"
          class="nav-menu"
        >
          <template v-if="userRole === 'manager'">
            <el-menu-item index="/admin">后台管理</el-menu-item>
          </template>
          <template v-else-if="userRole === 'boss'">
            <el-menu-item index="/owner">商家管理</el-menu-item>
          </template>
          <template v-else>
            <el-menu-item index="/">首页</el-menu-item>
            <el-menu-item index="/search">搜索</el-menu-item>
            <el-menu-item index="/chat" v-if="isLoggedIn">AI助手</el-menu-item>
            <el-menu-item index="/profile" v-if="isLoggedIn">个人中心</el-menu-item>
          </template>
        </el-menu>
        <div class="user-section">
          <template v-if="isLoggedIn">
            <el-avatar :size="32" :src="user?.avatar || ''" />
            <span class="username">{{ user?.username }}</span>
            <el-button text @click="logout">退出</el-button>
          </template>
          <template v-else>
            <el-button type="primary" @click="goLogin">登录</el-button>
          </template>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>

    <!-- ❌ 全局 AI 助手已删除 -->
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ElMessage } from "element-plus";

// ❌ 已删除 AIAssistant 导入

const router = useRouter();
const route = useRoute();
const user = ref(null);

const userRole = computed(() => user.value?.role || null);
const isLoggedIn = computed(() => !!localStorage.getItem("token"));
const activeMenu = computed(() => route.path);

const goHome = () => {
  if (userRole.value === 'manager') {
    router.push("/admin");
  } else if (userRole.value === 'boss') {
    router.push("/owner");
  } else {
    router.push("/");
  }
};
const goLogin = () => router.push("/login");
const handleMenuSelect = (index) => router.push(index);

const logout = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("user");
  user.value = null;
  ElMessage.success("已退出");
  router.push("/login");
  setTimeout(() => {
    window.location.reload();
  }, 300);
};

const loadUser = () => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      user.value = JSON.parse(userStr);
    } catch {}
  }
};

const handleUserUpdated = () => {
  loadUser();
};

onMounted(() => {
  loadUser();
  window.addEventListener("user-updated", handleUserUpdated);
});

onUnmounted(() => {
  window.removeEventListener("user-updated", handleUserUpdated);
});
</script>

<style scoped>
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
.header-left .logo {
  font-size: 22px;
  font-weight: 700;
  color: #e67e22;
  cursor: pointer;
}
.nav-menu {
  flex: 1;
  border-bottom: none;
  margin-left: 30px;
}
.user-section {
  display: flex;
  align-items: center;
  gap: 12px;
}
.username {
  font-size: 14px;
  color: #333;
}
:deep(.el-main) {
  padding-top: 64px;
}
</style>
