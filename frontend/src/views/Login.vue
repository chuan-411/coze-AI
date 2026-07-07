<!--
  ================================================================
  登录/注册页面（Login.vue）
  功能：
    - 支持登录和注册两种模式的切换
    - 登录：提交用户名和密码，后端验证成功后存储 token 和用户信息，并根据角色跳转
    - 注册：提交用户名、密码、确认密码、邮箱（选填）、角色（个人/商家）
    - 表单校验：用户名、密码、确认密码一致性、邮箱格式等
  权限：未登录用户可访问，已登录用户将被路由守卫重定向到对应首页
  数据来源：后端 /api/auth/login 和 /api/auth/register 接口
  依赖：Element Plus 组件库、Vue Router、Axios 请求封装
  ================================================================
-->
<template>
  <div class="login-container">
    <!-- 登录卡片 -->
    <el-card class="login-box" shadow="hover">
      <!-- 标题 -->
      <h1>🍜 美食推荐</h1>
      <h2>{{ isLogin ? "登录" : "注册" }}</h2>
      <!-- 表单：登录或注册共用 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="0"
        @submit.prevent="submit"
      >
        <!-- 用户名 -->
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="用户名"
            prefix-icon="User"
          />
        </el-form-item>
        <!-- 密码 -->
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <!-- 确认密码（仅注册模式显示） -->
        <el-form-item v-if="!isLogin" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="确认密码"
            prefix-icon="Lock"
          />
        </el-form-item>
        <!-- 邮箱（仅注册模式显示，选填） -->
        <el-form-item v-if="!isLogin" prop="email">
          <el-input
            v-model="form.email"
            placeholder="邮箱（选填）"
            prefix-icon="Message"
          />
        </el-form-item>
        <!-- 角色选择（仅注册模式显示，选择个人或商家） -->
        <el-form-item v-if="!isLogin" prop="role">
          <el-select
            v-model="form.role"
            placeholder="选择账号类型"
            style="width: 100%"
          >
            <el-option label="个人账号" value="user" />
            <el-option label="商家账号" value="boss" />
          </el-select>
        </el-form-item>
        <!-- 提交按钮 -->
        <el-form-item>
          <el-button
            type="primary"
            native-type="submit"
            :loading="loading"
            class="submit-btn"
          >
            {{ isLogin ? "登录" : "注册" }}
          </el-button>
        </el-form-item>
        <!-- 切换登录/注册 -->
        <div class="switch-link">
          <span @click="toggleMode">
            {{ isLogin ? "没有账号？立即注册" : "已有账号？去登录" }}
          </span>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
/**
 * Login 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 依赖：
 *   - vue-router：用于登录成功后跳转
 *   - element-plus：UI 组件（ElMessage、ElMessageBox 等）
 *   - axios：封装后的请求实例
 * 功能：
 *   1. 登录/注册模式切换
 *   2. 表单校验（用户名、密码、确认密码、邮箱格式）
 *   3. 提交登录或注册请求
 *   4. 登录成功后存储 token 和用户信息，根据角色跳转
 *   5. 注册成功后自动切换到登录模式
 */
import { ref, reactive } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import axios from "../utils/request";
// ============================================================
// 路由实例
// ============================================================
const router = useRouter();
// ============================================================
// 响应式状态
// ============================================================

/** 是否为登录模式（true: 登录, false: 注册） */
const isLogin = ref(true);
/** 提交按钮加载状态 */
const loading = ref(false);
/** 表单引用（用于校验） */
const formRef = ref();
/** 表单数据对象 */
const form = reactive({
  username: "",
  password: "",
  confirmPassword: "",
  email: "",
  role: "user", // 默认个人账号
});
// ============================================================
// 表单校验规则
// ============================================================

/**
 * 自定义校验：确认密码必须与密码一致
 */
const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error("两次密码不一致"));
  } else {
    callback();
  }
};
/** 表单校验规则 */
const rules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
  confirmPassword: [
    { required: true, message: "请再次输入密码", trigger: "blur" },
    { validator: validateConfirm, trigger: "blur" },
  ],
  email: [{ type: "email", message: "邮箱格式不正确", trigger: "blur" }],
  role: [{ required: true, message: "请选择账号类型", trigger: "change" }], // 新增角色校验
};
// ============================================================
// 交互函数
// ============================================================

/**
 * 切换登录/注册模式
 * 清空表单验证状态，重置额外字段（确认密码、邮箱、角色）
 */
const toggleMode = () => {
  isLogin.value = !isLogin.value;
  // 清空注册相关字段（避免切换后残留）
  form.confirmPassword = "";
  form.email = "";
  form.role = "user"; // 切换时重置为默认
  // 清除校验状态
  formRef.value?.clearValidate();
};
/**
 * 提交表单（登录或注册）
 * 1. 校验表单
 * 2. 根据 isLogin 决定调用登录或注册接口
 * 3. 登录成功：存储 token 和用户信息，根据角色跳转，并刷新页面（确保状态更新）
 * 4. 注册成功：提示成功，自动切换到登录模式
 */
const submit = async () => {
  // 触发表单校验
  if (!formRef.value) return;
  await formRef.value.validate();
  loading.value = true;
  try {
    // 根据模式选择接口 URL
    const url = isLogin.value ? "/auth/login" : "/auth/register";
    // 构造请求体
    const payload = isLogin.value
      ? { username: form.username, password: form.password }
      : {
          username: form.username,
          password: form.password,
          email: form.email,
          role: form.role,
        };
    const res = await axios.post(url, payload);
    if (res.data.code === 200) {
      if (isLogin.value) {
        // ===== 登录成功 =====
        const { token, refreshToken, userInfo } = res.data.data;
        // 存储 Access Token、Refresh Token 和用户信息到 localStorage
        // Access Token：用于日常 API 认证，有效期较短（默认24小时）
        localStorage.setItem('token', token);
        // Refresh Token：用于在 Access Token 过期时获取新的 Access Token，有效期更长（默认7天）
        localStorage.setItem('refreshToken', refreshToken);
        localStorage.setItem('user', JSON.stringify(userInfo));
        ElMessage.success('登录成功');

        // 根据角色跳转到对应首页
        const role = userInfo?.role || "user";
        switch (role) {
          case "manager":
            router.push("/admin");
            break;
          case "boss":
            router.push("/owner");
            break;
          default:
            router.push("/");
        }
      } else {
        // ===== 注册成功 =====
        ElMessage.success("注册成功，请登录");
        // 切换到登录模式
        isLogin.value = true;
        // 清空表单中的密码等字段
        form.password = "";
        form.confirmPassword = "";
        form.email = "";
        form.role = "user";
      }
    } else {
      // 后端返回的业务错误（如用户名已存在）
      ElMessage.error(res.data.message || "操作失败");
    }
  } catch (error) {
    // 网络错误或其他异常
    ElMessage.error("请求失败，请检查网络");
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
/* 页面容器：全屏居中，背景色 */
.login-container {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f8f4ef;
}
/* 登录卡片：固定宽度，内边距，圆角 */
.login-box {
  width: 380px;
  padding: 30px 28px;
  border-radius: 16px;
}
/* 标题样式 */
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
/* 提交按钮：全宽，橙色主题 */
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
/* 切换链接：居中，可点击 */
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
