/**
 * Vue Router 路由配置文件
 *
 * 该文件定义了整个前端应用的路由规则，并实现了基于 JWT Token 和用户角色（role）的权限控制（路由守卫）。
 *
 * 路由元信息（meta）：
 * - requiresAuth: 是否需要登录才能访问
 * - roles: 允许访问的角色列表（如 ['manager'] 仅管理员可访问）
 *
 * 权限控制逻辑：
 * 1. 未登录用户访问需要登录的页面 → 跳转登录页
 * 2. 已登录用户访问登录页 → 根据角色自动跳转至对应首页
 * 3. 不同角色（普通用户、管理员、商户）访问页面时，若 URL 不匹配其角色权限，
 *    会自动重定向到其对应的专属首页（管理员 -> /admin，商户 -> /owner，普通用户 -> /）
 * 4. 若路由明确要求特定角色（meta.roles），则校验当前用户角色是否匹配，
 *    不匹配则重定向至对应角色的首页。
 */
import { createRouter, createWebHistory } from "vue-router";
// 路由懒加载：使用动态导入代替静态导入，减少首屏加载时间
const Home = () => import("../views/Home.vue");
const Login = () => import("../views/Login.vue");
const ChatView = () => import("../views/ChatView.vue");
const Profile = () => import("../views/Profile.vue");
const Search = () => import("../views/Search.vue");
const Detail = () => import("../views/Detail.vue");
const AdminDashboard = () => import("../views/AdminDashboard.vue");
const OwnerDashboard = () => import("../views/OwnerDashboard.vue");
const NoticeDetail = () => import("../views/NoticeDetail.vue");
const NoticeList = () => import("../views/NoticeList.vue");
const Favorites = () => import("../views/Favorites.vue");
const Reviews = () => import("../views/Reviews.vue");

// ======================== 路由定义 ========================
/**
 * 路由配置数组
 * 每个路由对象包含：
 * - path: URL 路径
 * - component: 对应的 Vue 组件（使用动态导入实现懒加载）
 * - name: 可选，命名路由（便于编程式导航）
 * - meta: 元信息，用于权限控制
 */
const routes = [
  /**
   * 首页路由（首屏核心路由）
   * 使用动态导入，仅在访问时加载组件代码
   */
  { 
    path: "/", 
    component: () => import("../views/Home.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * 搜索页路由
   * 用户主动搜索时才加载，延迟加载不影响首屏
   */
  { 
    path: "/search", 
    component: () => import("../views/Search.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * 登录页路由（首屏核心路由）
   * 用户未登录时的入口页面
   */
  { 
    path: "/login", 
    component: () => import("../views/Login.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * AI助手聊天页面
   * 用户主动进入时才加载，包含较多资源（聊天组件、AI相关逻辑）
   */
  { 
    path: "/chat", 
    component: () => import("../views/ChatView.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * 个人中心页面（需登录）
   * 包含用户信息、收藏、订单、反馈等多个子模块，代码体积较大
   */
  { 
    path: "/profile", 
    component: () => import("../views/Profile.vue"), 
    meta: { requiresAuth: true } 
  },
  
  /**
   * 餐厅详情页面
   * 用户点击餐厅卡片时才加载，包含餐厅详情、评论、菜单等
   */
  { 
    path: "/restaurant/:id", 
    component: () => import("../views/Detail.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * 管理员后台首页（需登录且角色为管理员）
   * 包含用户管理、餐厅管理、公告管理等管理功能，代码体积较大
   */
  {
    path: "/admin",
    component: () => import("../views/AdminDashboard.vue"),
    meta: { requiresAuth: true, roles: ["manager"] },
  },
  
  /**
   * 商家后台首页（需登录且角色为商户）
   * 包含订单管理、预约管理、反馈管理等商家功能
   */
  {
    path: "/owner",
    component: () => import("../views/OwnerDashboard.vue"),
    meta: { requiresAuth: true, roles: ["boss"] },
  },
  
  /**
   * 公告列表页面
   * 用户主动查看公告时才加载
   */
  { 
    path: "/notices", 
    component: () => import("../views/NoticeList.vue"), 
    meta: { requiresAuth: false } 
  },
  
  /**
   * 公告详情页面
   * 用户点击公告时才加载
   */
  {
    path: "/notice/:id",
    component: () => import("../views/NoticeDetail.vue"),
    meta: { requiresAuth: false },
  },
  
  /**
   * 收藏页面（需登录）
   * 用户主动查看收藏时才加载
   */
  {
    path: "/favorites",
    name: "Favorites",
    component: () => import("../views/Favorites.vue"),
    meta: { requiresAuth: true },
  },
  
  /**
   * 评论页面（需登录）
   * 用户主动查看评论时才加载
   */
  {
    path: "/reviews",
    name: "Reviews",
    component: () => import("../views/Reviews.vue"),
    meta: { requiresAuth: true },
  },
];
// ======================== 创建路由实例 ========================
const router = createRouter({
  history: createWebHistory(),
  routes,
});
// ======================== 全局前置守卫 ========================
/**
 * 在每次路由跳转前执行，用于：
 * 1. 检查登录状态（token）
 * 2. 根据角色限制访问
 * 3. 自动重定向到合适的首页
 * 4. 支持"记住我"功能：当token过期但有refreshToken时，自动刷新token
 *
 * @param {RouteLocationNormalized} to   即将进入的目标路由
 * @param {RouteLocationNormalized} from 当前正要离开的路由
 */

import axios from "../utils/request";
import { useUserStore } from "../stores/user";

router.beforeEach(async (to, from) => {
  // ----- 1. 获取用户凭证和用户信息 -----
  const token = localStorage.getItem('token')
  const refreshToken = localStorage.getItem('refreshToken')
  const userStr = localStorage.getItem('user')
  let user = null
  try {
    if (userStr) user = JSON.parse(userStr)
  } catch (error){}

  // ----- 2. 未登录访问需要登录的页面 -> 尝试自动登录或跳转登录页 -----
  if (to.meta.requiresAuth && !token) {
    // 如果有refreshToken，尝试自动登录（记住我功能）
    if (refreshToken && user) {
      try {
        const res = await axios.post('/auth/refresh', null, {
          headers: { Authorization: `Bearer ${refreshToken}` }
        })
        if (res.data.code === 200) {
          const data = res.data.data || {}
          const newToken = data.token || data.accessToken
          const newRefreshToken = data.refreshToken || data.refresh_token
          if (newToken) {
            localStorage.setItem('token', newToken)
            if (newRefreshToken) {
              localStorage.setItem('refreshToken', newRefreshToken)
            }
            const userStore = useUserStore()
            userStore.login(newToken, user)
          }
        } else {
          // 刷新失败，清除凭证
          localStorage.removeItem('token')
          localStorage.removeItem('refreshToken')
          localStorage.removeItem('user')
          return '/login'
        }
      } catch {
        // 刷新失败，清除凭证
        localStorage.removeItem('token')
        localStorage.removeItem('refreshToken')
        localStorage.removeItem('user')
        return '/login'
      }
    } else {
      return '/login'
    }
  }

  // 如果 token 存在但 user 不存在或解析失败，清除无效凭证
  if (token && !user) {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    if (to.path === '/login') {
      return true
    } else {
      return '/login'
    }
  }

  // ----- 3. 已登录用户访问登录页 -> 根据角色自动跳转至对应首页 -----
  if (to.path === '/login' && token) {
    if (user?.role === 'manager') {
      return '/admin'
    } else if (user?.role === 'boss') {
      return '/owner'
    } else {
      return '/'
    }
  }

  // ----- 4. 管理员用户禁止访问普通用户页面 -----
  if (user?.role === 'manager') {
    if (['/', '/search', '/chat', '/profile'].includes(to.path)) {
      return '/admin'
    }
  }

  // ----- 5. 商户用户禁止访问普通用户页面 -----
  if (user?.role === 'boss') {
    if (['/', '/search', '/chat', '/profile'].includes(to.path)) {
      return '/owner'
    }
  }

  // ----- 6. 检查路由元信息中是否指定了允许的角色 -----
  if (to.meta.roles) {
    if (!user || !to.meta.roles.includes(user.role)) {
      if (user?.role === 'manager') {
        return '/admin'
      } else if (user?.role === 'boss') {
        return '/owner'
      } else {
        return '/'
      }
    }
  }

  // ----- 7. 所有检查通过，放行 -----
  return true
})
// ======================== 导出路由实例 ========================
export default router