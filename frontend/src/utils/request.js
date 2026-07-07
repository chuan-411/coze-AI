/**
 * Axios HTTP 请求封装
 *
 * 该文件创建了一个 Axios 实例，并配置了请求/响应拦截器，用于统一管理：
 * - 基础 URL 配置（所有请求自动添加 /api 前缀）
 * - 超时时间设置（10秒）
 * - 请求头自动携带 JWT Token（从 localStorage 读取）
 * - 响应拦截处理 401 未授权（自动清除失效凭证并跳转登录页）
 *
 * 设计理念：
 * 1. 单例实例：全局复用同一个 axios 实例，避免重复配置。
 * 2. 拦截器分离：请求拦截器负责添加凭证，响应拦截器负责统一错误处理。
 * 3. 无侵入式：业务代码无需关心 Token 管理和 401 处理，专注于业务逻辑。
 *
 * 使用方法：
 *   import request from '@/utils/request'
 *   const response = await request.get('/users/profile')
 */
import axios from 'axios'

const sanitizeInput = (str) => {
  if (!str) return ''
  let result = str.trim()
  
  // 第一步：移除危险标签和脚本
  result = result.replace(/<script[^>]*>[\s\S]*?<\/script>/gi, '')
  result = result.replace(/<iframe[^>]*>[\s\S]*?<\/iframe>/gi, '')
  result = result.replace(/javascript:/gi, '')
  result = result.replace(/on\w+\s*=\s*["'].*?["']/gi, '')
  
  // 第二步：HTML实体转义，防止XSS攻击
  // 转义顺序很重要：先转义 &，防止其他转义字符被二次转义
  result = result.replace(/&/g, '&amp;')
  result = result.replace(/</g, '&lt;')
  result = result.replace(/>/g, '&gt;')
  result = result.replace(/"/g, '&quot;')
  result = result.replace(/'/g, '&#39;')
  
  return result
}
// ======================== 创建 Axios 实例 ========================

/**
 * 创建一个 Axios 实例，而非直接使用 axios 默认实例。
 * 优势：可以配置多个不同 baseURL 的实例（如 /api 和 /oauth），互不干扰。
 */
const instance = axios.create({
    baseURL: '/api',  // 所有请求自动添加 /api 前缀（配合后端 Controller 的 @RequestMapping）
    timeout: 10000
})

// ======================== 请求拦截器 ========================

/**
 * 请求拦截器：在请求发送前自动添加 Authorization 头
 *
 * 业务逻辑：
 * 1. 从 localStorage 读取存储的 JWT Token（键名为 'token'）。
 * 2. 若 Token 存在，则在请求头中添加 `Authorization: Bearer ${token}`。
 * 3. 后端通过 JwtInterceptor 解析该 Token，获取 userId。
 *
 */
instance.interceptors.request.use(config => {
    const token = localStorage.getItem('token')
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }

    if (config.params) {
        for (const key in config.params) {
            if (typeof config.params[key] === 'string') {
                config.params[key] = sanitizeInput(config.params[key])
            }
        }
    }

    if (config.data && typeof config.data === 'object') {
        for (const key in config.data) {
            if (typeof config.data[key] === 'string') {
                config.data[key] = sanitizeInput(config.data[key])
            }
        }
    }

    return config
}, error => {
    return Promise.reject(error)
})

// ======================== 响应拦截器 ========================

/**
 * 响应拦截器：统一处理 HTTP 响应和错误
 *
 * 核心功能：
 * 1. 成功响应：直接透传，不做额外处理（业务数据由调用方解析）。
 * 2. 错误响应：捕获 401 状态码，执行“未授权”处理逻辑。
 *
 * 401 处理流程（自动登录失效）：
 * 1. 清除 localStorage 中的 token 和 user 信息（清理失效凭证）。
 * 2. 使用 window.location.href 强制跳转至登录页（刷新页面，重置应用状态）。
 *
 * 注意：
 * - 此拦截器不会阻止业务代码中的 catch 块，调用方仍需自行处理业务异常（如 400、500）。
 */
instance.interceptors.response.use(response => {
    if (response.data && response.data.data === null) {
        response.data.data = []
    }
    return response
}, error => {
    // 如果错误响应中存在 response 且状态码为 401（未授权/Token 过期）
    if (error.response && error.response.status === 401) {
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        // 强制跳转登录页（使用 window.location 确保页面刷新，重置所有状态）
        window.location.href = '/login'
    }
    // 将错误继续抛出，供业务代码中的 catch 块处理
    return Promise.reject(error)
})
// ======================== 导出实例 ========================
export default instance