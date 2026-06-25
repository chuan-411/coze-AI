<template>
  <div id="app">
    <!-- ===== 导航栏 ===== -->
    <nav class="navbar">
      <span class="logo">🍜 美食推荐</span>
      <div class="nav-right">
        <div class="nav-links">
          <router-link to="/" class="nav-btn" active-class="active">🏠 首页</router-link>
          <router-link to="/chat" class="nav-btn" active-class="active">🤖 AI 助手</router-link>
        </div>
        <!-- ===== 用户区域 ===== -->
        <div class="user-section">
          <template v-if="isLoggedIn">
            <router-link to="/profile" class="username">👤 {{ user?.username }}</router-link>
            <button class="logout-btn" @click="logout">退出</button>
          </template>
          <router-link v-else to="/login" class="login-btn">登录</router-link>
        </div>
      </div>
    </nav>

    <!-- 🔥 路由出口：页面内容在这里渲染 -->
    <router-view />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const user = ref(null)
const isLoggedIn = computed(() => !!user.value)

const logout = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  user.value = null
  router.push('/login')
}

onMounted(() => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      user.value = JSON.parse(userStr)
    } catch {
      user.value = null
    }
  }
})
</script>

<style scoped>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}
html,
body {
  height: 100vh;
  overflow: hidden;
}
#app {
  width: 100vw;
  height: 100vh;
  max-width: 100vw;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  padding: 14px 20px;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
  background: #f8f4ef;
}

/* ===== 导航栏 ===== */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 16px;
  background: white;
  border-radius: 14px;
  box-shadow: 0 2px 10px rgba(0,0,0,0.04);
  flex-shrink: 0;
  margin-bottom: 12px;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo {
  font-size: 20px;
  font-weight: 700;
  color: #e67e22;
}

.nav-links {
  display: flex;
  gap: 8px;
}

.nav-btn {
  padding: 6px 18px;
  border: none;
  border-radius: 20px;
  background: transparent;
  cursor: pointer;
  font-size: 14px;
  color: #666;
  transition: 0.2s;
  text-decoration: none;
}
.nav-btn:hover {
  background: #f5ede6;
}
.nav-btn.active {
  background: #e67e22;
  color: white;
}

/* ===== 用户区域 ===== */
.user-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.username {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.login-btn {
  padding: 6px 18px;
  border: none;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: 0.2s;
  background: #e67e22;
  color: white;
  text-decoration: none;
}
.login-btn:hover {
  background: #d35400;
}

.logout-btn {
  padding: 6px 18px;
  border: none;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: 0.2s;
  background: #f0ebe6;
  color: #555;
}
.logout-btn:hover {
  background: #e8ddd2;
}
</style>