<template>
  <div class="login-container">
    <el-card class="login-box" shadow="hover">
      <h1>🍜 美食推荐</h1>
      <h2>{{ isLogin ? '登录' : '注册' }}</h2>
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="0"
        @submit.prevent="submit"
      >
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item v-if="!isLogin" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" prefix-icon="Lock" />
        </el-form-item>
        <el-form-item v-if="!isLogin" prop="email">
          <el-input v-model="form.email" placeholder="邮箱（选填）" prefix-icon="Message" />
        </el-form-item>
        <!-- 新增角色选择，仅注册时显示 -->
        <el-form-item v-if="!isLogin" prop="role">
          <el-select v-model="form.role" placeholder="选择账号类型" style="width:100%">
            <el-option label="个人账号" value="user" />
            <el-option label="商家账号" value="boss" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading" class="submit-btn">
            {{ isLogin ? '登录' : '注册' }}
          </el-button>
        </el-form-item>
        <div class="switch-link">
          <span @click="toggleMode">
            {{ isLogin ? '没有账号？立即注册' : '已有账号？去登录' }}
          </span>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from '../utils/request'

const router = useRouter()
const isLogin = ref(true)
const loading = ref(false)
const formRef = ref()

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  role: 'user' // 默认个人账号
})

const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  role: [{ required: true, message: '请选择账号类型', trigger: 'change' }] // 新增角色校验
}

const toggleMode = () => {
  isLogin.value = !isLogin.value
  form.confirmPassword = ''
  form.email = ''
  form.role = 'user' // 切换时重置为默认
  formRef.value?.clearValidate()
}

const submit = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  loading.value = true
  try {
    const url = isLogin.value ? '/auth/login' : '/auth/register'
    // 注册时携带 role
    const payload = isLogin.value
      ? { username: form.username, password: form.password }
      : { username: form.username, password: form.password, email: form.email, role: form.role }
    const res = await axios.post(url, payload)
    if (res.data.code === 200) {
      if (isLogin.value) {
        const { token, userInfo } = res.data.data
        localStorage.setItem('token', token)
        localStorage.setItem('user', JSON.stringify(userInfo))
        ElMessage.success('登录成功')
        const role = userInfo?.role || 'user'
        switch (role) {
          case 'manager':
            router.push('/admin')
            break
          case 'boss':
            router.push('/owner')
            break
          default:
            router.push('/')
        }
        setTimeout(() => {
          window.location.reload()
        }, 300)
      } else {
        ElMessage.success('注册成功，请登录')
        isLogin.value = true
        form.password = ''
        form.confirmPassword = ''
        form.email = ''
        form.role = 'user'
      }
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('请求失败，请检查网络')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f8f4ef;
}
.login-box {
  width: 380px;
  padding: 30px 28px;
  border-radius: 16px;
}
.login-box h1 {
  text-align: center;
  color: #e67e22;
  font-size: 28px;
  margin: 0 0 4px;
}
.login-box h2 {
  text-align: center;
  font-weight: 400;
  color: #555;
  margin: 0 0 24px;
}
.submit-btn {
  width: 100%;
  margin-top: 8px;
  background: #e67e22;
  border-color: #e67e22;
}
.submit-btn:hover {
  background: #d35400;
  border-color: #d35400;
}
.switch-link {
  text-align: center;
  margin-top: 12px;
  color: #888;
  cursor: pointer;
}
.switch-link span:hover {
  color: #e67e22;
}
</style>