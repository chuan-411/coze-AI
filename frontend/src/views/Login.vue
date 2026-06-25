<template>
  <div class="login-container">
    <div class="login-box">
      <h1>🍜 美食推荐系统</h1>
      <h2>{{ isLogin ? '登录' : '注册' }}</h2>
      <form @submit.prevent="submit">
        <div class="form-group">
          <input v-model="form.username" placeholder="用户名" required />
        </div>
        <div class="form-group">
          <input v-model="form.password" type="password" placeholder="密码" required />
        </div>
        <div class="form-group" v-if="!isLogin">
          <input v-model="form.email" type="email" placeholder="邮箱（可选）" />
        </div>
        <button type="submit" class="submit-btn">
          {{ isLogin ? '登录' : '注册' }}
        </button>
      </form>
      <p class="switch-link">
        <span @click="toggleMode">
          {{ isLogin ? '没有账号？立即注册' : '已有账号？去登录' }}
        </span>
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../utils/request'

const router = useRouter()
const isLogin = ref(true)

const form = reactive({
  username: '',
  password: '',
  email: ''
})

const toggleMode = () => {
  isLogin.value = !isLogin.value
  form.email = ''
}

const submit = async () => {
  try {
    const url = isLogin.value ? '/auth/login' : '/auth/register'
    const res = await axios.post(url, form)
    if (res.data.code === 200) {
      if (isLogin.value) {
        // 登录成功，保存token和用户信息
        localStorage.setItem('token', res.data.data.token)
        localStorage.setItem('user', JSON.stringify(res.data.data.user))
        router.push('/')
      } else {
        // 注册成功，自动切换到登录
        alert('注册成功，请登录')
        isLogin.value = true
      }
    } else {
      alert(res.data.message)
    }
  } catch (error) {
    alert('请求失败，请稍后重试')
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #f8f4ef, #fce4d6);
}
.login-box {
  background: white;
  padding: 40px 32px;
  border-radius: 20px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.08);
  width: 360px;
  text-align: center;
}
.login-box h1 {
  color: #e67e22;
  font-size: 28px;
  margin-bottom: 8px;
}
.login-box h2 {
  font-size: 20px;
  color: #333;
  margin-bottom: 24px;
}
.form-group {
  margin-bottom: 16px;
}
.form-group input {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid #e0d6cc;
  border-radius: 10px;
  font-size: 14px;
  box-sizing: border-box;
}
.form-group input:focus {
  outline: none;
  border-color: #e67e22;
}
.submit-btn {
  width: 100%;
  padding: 12px;
  background: #e67e22;
  color: white;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  cursor: pointer;
  transition: background 0.2s;
}
.submit-btn:hover {
  background: #d35400;
}
.switch-link {
  margin-top: 16px;
  color: #888;
  font-size: 14px;
  cursor: pointer;
}
.switch-link span:hover {
  color: #e67e22;
}
</style>