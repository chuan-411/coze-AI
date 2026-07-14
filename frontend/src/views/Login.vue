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
        <!-- 密码强度提示（仅注册模式显示） -->
        <div v-if="!isLogin && passwordStrengthText" class="password-strength">
          <div class="strength-bar">
            <div
              v-for="i in 4"
              :key="i"
              class="strength-segment"
              :class="getStrengthClass(i)"
            ></div>
          </div>
          <span class="strength-text">{{ passwordStrengthText }}</span>
        </div>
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
        <!-- 记住我（仅登录模式显示） -->
        <el-form-item v-if="isLogin" class="remember-me">
          <el-checkbox v-model="rememberMe">记住我</el-checkbox>
        </el-form-item>
        <!-- 账号锁定提示（仅登录模式显示） -->
        <el-form-item v-if="isLogin && lockTimeRemaining > 0">
          <div class="lock-warning">
            <el-icon class="lock-icon"><Lock /></el-icon>
            <span
              >账号已被锁定，剩余
              {{ Math.ceil(lockTimeRemaining / 60) }} 分钟</span
            >
          </div>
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
import { ref, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { Lock } from "@element-plus/icons-vue";
import axios, { clearAllCache } from "../utils/request";
import { useUserStore } from '../stores/user';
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
/** 记住我选项 */
const rememberMe = ref(false);
/** 登录失败次数 */
const loginFailCount = ref(0);
/** 账号锁定剩余时间（秒） */
const lockTimeRemaining = ref(0);
/** 密码强度等级（0-3：弱、中、强、非常强） */
const passwordStrength = ref(0);
/** 密码强度提示文字 */
const passwordStrengthText = ref("");
/** 表单数据对象 */
const form = reactive({
  username: "",
  password: "",
  confirmPassword: "",
  email: "",
  role: "user", // 默认个人账号
});
/** 用户状态管理实例 */
const userStore = useUserStore();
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

/**
 * 密码复杂度校验器（注册时使用）
 * 密码必须满足以下条件：
 * - 长度至少8位，不超过64位
 * - 包含至少一个大写字母
 * - 包含至少一个小写字母
 * - 包含至少一个数字
 * - 包含至少一个特殊字符（!@#$%^&*等）
 */
const validatePasswordStrength = (rule, value, callback) => {
  if (!value) {
    callback();
    return;
  }

  if (!isLogin.value) {
    if (value.length < 8) {
      callback(new Error("密码长度至少8位"));
      return;
    }
    if (value.length > 64) {
      callback(new Error("密码长度不能超过64位"));
      return;
    }
    if (!/[A-Z]/.test(value)) {
      callback(new Error("密码必须包含至少一个大写字母"));
      return;
    }
    if (!/[a-z]/.test(value)) {
      callback(new Error("密码必须包含至少一个小写字母"));
      return;
    }
    if (!/[0-9]/.test(value)) {
      callback(new Error("密码必须包含至少一个数字"));
      return;
    }
    if (!/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>/?]/.test(value)) {
      callback(new Error("密码必须包含至少一个特殊字符（如!@#$%^&*）"));
      return;
    }
  }

  const strength = calculatePasswordStrength(value);
  passwordStrength.value = strength;
  callback();
};

/**
 * 计算密码强度
 * @param {string} password - 密码字符串
 * @returns {number} 强度等级（0-3）
 */
const calculatePasswordStrength = (password) => {
  if (!password) {
    passwordStrengthText.value = "";
    return 0;
  }

  let score = 0;

  // 长度检查
  if (password.length >= 8) score += 1;
  if (password.length >= 10) score += 1;
  if (password.length >= 12) score += 1;

  // 字符类型检查（与后端规则一致）
  if (/[A-Z]/.test(password)) score += 1;
  if (/[a-z]/.test(password)) score += 1;
  if (/[0-9]/.test(password)) score += 1;
  if (/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>/?]/.test(password)) score += 1;

  // 归一化到 0-3 等级
  let level = 0;
  if (score >= 6) {
    level = 3;
    passwordStrengthText.value = "非常强";
  } else if (score >= 4) {
    level = 2;
    passwordStrengthText.value = "强";
  } else if (score >= 2) {
    level = 1;
    passwordStrengthText.value = "中等";
  } else {
    level = 0;
    passwordStrengthText.value = "弱";
  }

  return level;
};

/**
 * 获取密码强度样式类
 * 根据当前密码强度等级和段索引返回对应的样式类
 * @param {number} index - 强度条段索引（1-4）
 * @returns {string} 样式类名
 */
const getStrengthClass = (index) => {
  if (index <= passwordStrength.value) {
    switch (passwordStrength.value) {
      case 0:
        return "weak";
      case 1:
        return "medium";
      case 2:
        return "strong";
      case 3:
        return "very-strong";
      default:
        return "";
    }
  }
  return "";
};

/** 表单校验规则 */
const rules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    { validator: validatePasswordStrength, trigger: "blur" },
  ],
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
 * 登录失败限制常量
 * - MAX_FAIL_COUNT：最大失败次数，超过后锁定账号
 * - LOCK_DURATION：账号锁定时长（秒）
 */
const MAX_FAIL_COUNT = 5;
const LOCK_DURATION = 300; // 5分钟

/**
 * 生成按用户名区分的登录失败记录 key
 * 【关键修改】原来使用全局 key "loginFailRecord"，导致所有用户共用一个锁
 * 现在改为按用户名区分："loginFailRecord_{username}"，每个账号独立锁定
 * @param {string} username - 用户名
 * @returns {string} 本地存储 key
 */
const getLoginFailRecordKey = (username) => {
  return `loginFailRecord_${username}`;
};

/**
 * 获取指定用户名的登录失败记录
 * @param {string} username - 用户名
 * @returns {Object} 包含失败次数和锁定时间的对象
 */
const getLoginFailRecord = (username) => {
  const key = getLoginFailRecordKey(username);
  const record = localStorage.getItem(key);
  return record ? JSON.parse(record) : {};
};

/**
 * 保存指定用户名的登录失败记录到本地存储
 * @param {string} username - 用户名
 * @param {Object} record - 登录失败记录
 */
const saveLoginFailRecord = (username, record) => {
  const key = getLoginFailRecordKey(username);
  localStorage.setItem(key, JSON.stringify(record));
};

/**
 * 检查指定账号是否被锁定
 * 【关键修改】原来检查全局锁，现在按用户名检查独立锁
 * @param {string} username - 用户名
 * @returns {boolean} 是否被锁定
 */
const checkAccountLocked = (username) => {
  const record = getLoginFailRecord(username);
  const now = Date.now();

  // 如果锁定时间未过期，则账号被锁定
  if (record.lockTime && now < record.lockTime) {
    lockTimeRemaining.value = Math.ceil((record.lockTime - now) / 1000);
    return true;
  }

  // 锁定时间已过期，重置失败次数
  if (record.lockTime && now >= record.lockTime) {
    record.failCount = 0;
    record.lockTime = null;
    saveLoginFailRecord(username, record);
    loginFailCount.value = 0;
  }

  return false;
};

/**
 * 处理登录失败
 * 【关键修改】原来更新全局失败记录，现在按用户名更新独立记录
 * @param {string} username - 用户名
 */
const handleLoginFail = (username) => {
  const record = getLoginFailRecord(username);
  record.failCount = (record.failCount || 0) + 1;
  loginFailCount.value = record.failCount;

  // 超过最大失败次数，锁定账号
  if (record.failCount >= MAX_FAIL_COUNT) {
    record.lockTime = Date.now() + LOCK_DURATION * 1000;
    lockTimeRemaining.value = LOCK_DURATION;
    saveLoginFailRecord(username, record);
    ElMessage.error(`账号已被锁定，请${LOCK_DURATION / 60}分钟后再试`);
  } else {
    const remaining = MAX_FAIL_COUNT - record.failCount;
    saveLoginFailRecord(username, record);
    ElMessage.error(`登录失败，还剩${remaining}次机会`);
  }
};

/**
 * 提交表单（登录或注册）
 * 1. 校验表单
 * 2. 根据 isLogin 决定调用登录或注册接口
 * 3. 登录成功：存储 token 和用户信息，根据角色跳转，并刷新页面（确保状态更新）
 * 4. 注册成功：提示成功，自动切换到登录模式
 *
 * 【新增功能】
 * - 登录失败限制：连续失败5次后锁定账号5分钟
 * - 记住我：登录成功后保存用户名到 localStorage
 * - 错误提示细化：区分用户名不存在、密码错误、账号锁定等
 */
const submit = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (error) {
    return;
  }

  // 登录模式下检查账号是否被锁定
  if (isLogin.value && checkAccountLocked(form.username)) {
    ElMessage.error(
      `账号已被锁定，请${Math.ceil(lockTimeRemaining.value / 60)}分钟后再试`,
    );
    return;
  }

  loading.value = true;
  try {
    // 根据模式选择接口 URL
    const url = isLogin.value ? "/auth/login" : "/auth/register";
    // 构造请求体
    const payload = isLogin.value
      ? { username: form.username, password: form.password, rememberMe: rememberMe.value }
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
    const data = res.data.data || {};
    const token = data.token || data.accessToken || null;
    const refreshToken = data.refreshToken || data.refresh_token || null;
    const userInfo = data.userInfo || data.user || { username: form.username, role: 'user' };

    localStorage.setItem("refreshToken", refreshToken);
    userStore.login(token, userInfo);

    if (rememberMe.value) {
      localStorage.setItem("rememberUsername", form.username);
    } else {
      localStorage.removeItem("rememberUsername");
    }

    const record = getLoginFailRecord(form.username);
    record.failCount = 0;
    record.lockTime = null;
    saveLoginFailRecord(form.username, record);
    loginFailCount.value = 0;

    ElMessage.success("登录成功");

    clearAllCache();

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
    // 注册成功
    ElMessage.success("注册成功，请登录");
    isLogin.value = true;
    form.password = "";
    form.confirmPassword = "";
    form.email = "";
    form.role = "user";
  }
} else {
      // 后端返回的业务错误
      const message = res.data.message || "操作失败";

      // 登录模式下处理失败
      if (isLogin.value) {
        // 细化错误提示：根据后端返回的错误信息区分提示
        if (message.includes("不存在")) {
          ElMessage.error("用户名不存在");
        } else if (message.includes("密码")) {
          ElMessage.error("密码错误");
        } else if (message.includes("审核")) {
          ElMessage.error("账号尚未通过审核，请联系管理员");
        } else if (message.includes("锁定")) {
          ElMessage.error("账号已被锁定，请稍后再试");
        } else {
          ElMessage.error(message);
        }

        // 更新登录失败次数
        handleLoginFail(form.username);
      } else {
        // 注册模式下的错误提示
        if (message.includes("用户名已存在")) {
          ElMessage.error("用户名已被使用，请更换用户名");
        } else {
          ElMessage.error(message);
        }
      }
    }
  } catch (error) {
    console.error("登录请求异常:", error);
    ElMessage.error("请求失败，请检查网络");
  } finally {
    loading.value = false;
  }
};

/**
 * 组件挂载时初始化
 * 1. 读取记住的用户名（如果有）
 * 2. 检查账号锁定状态
 */
onMounted(() => {
  // 读取记住的用户名
  const savedUsername = localStorage.getItem("rememberUsername");
  if (savedUsername) {
    form.username = savedUsername;
    rememberMe.value = true;
    // 如果有记住的用户名，检查该账号的锁定状态
    checkAccountLocked(savedUsername);
  }
});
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
/* 密码强度指示器 */
.password-strength {
  margin-bottom: 12px;
}
.strength-bar {
  display: flex;
  gap: 4px;
  margin-bottom: 4px;
}
.strength-segment {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: #eee;
  transition: background-color 0.3s ease;
}
.strength-segment.weak {
  background: #ef4444;
}
.strength-segment.medium {
  background: #f59e0b;
}
.strength-segment.strong {
  background: #22c55e;
}
.strength-segment.very-strong {
  background: #3b82f6;
}
.strength-text {
  font-size: 12px;
  color: #888;
}
/* 记住我复选框 */
.remember-me {
  margin-bottom: 0;
}
/* 账号锁定警告 */
.lock-warning {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 12px;
  background: #fef2f2;
  border-radius: 8px;
  color: #dc2626;
  font-size: 13px;
}
.lock-icon {
  font-size: 14px;
}
</style>
