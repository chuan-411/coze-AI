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
 * - component: 对应的 Vue 组件
 * - name: 可选，命名路由（便于编程式导航）
 * - meta: 元信息，用于权限控制
 */
const routes = [
  { path: "/", component: Home, meta: { requiresAuth: false } },
  { path: "/search", component: Search, meta: { requiresAuth: false } },
  { path: "/login", component: Login, meta: { requiresAuth: false } },
  { path: "/chat", component: ChatView, meta: { requiresAuth: false } },
  { path: "/profile", component: Profile, meta: { requiresAuth: true } },
  { path: "/restaurant/:id", component: Detail, meta: { requiresAuth: false } },
  {
    path: "/admin",
    component: AdminDashboard,
    meta: { requiresAuth: true, roles: ["manager"] },
  },
  {
    path: "/owner",
    component: OwnerDashboard,
    meta: { requiresAuth: true, roles: ["boss"] },
  },
  { path: "/notices", component: NoticeList, meta: { requiresAuth: false } },
  {
    path: "/notice/:id",
    component: NoticeDetail,
    meta: { requiresAuth: false },
  },
  {
    path: "/favorites",
    name: "Favorites",
    component: Favorites,
    meta: { requiresAuth: true },
  },
  {
    path: "/reviews",
    name: "Reviews",
    component: Reviews,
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
 *
 * @param {RouteLocationNormalized} to   即将进入的目标路由
 * @param {RouteLocationNormalized} from 当前正要离开的路由
 * @param {Function} next               控制跳转的回调函数
 */

router.beforeEach((to, from, next) => {
  // ----- 1. 获取用户凭证和用户信息 -----
  const token = localStorage.getItem('token')   // 从 localStorage 获取 JWT Token
  const userStr = localStorage.getItem('user')   // 存储的用户信息（JSON 字符串）
  let user = null
  try {
    if (userStr) user = JSON.parse(userStr)  // 解析用户对象，可能包含 role、id、username 等
  } catch (error){}
  // ----- 2. 未登录访问需要登录的页面 -> 跳转登录页 -----
  if (to.meta.requiresAuth && !token) {
    next('/login')
    return
  }
  // ----- 3. 已登录用户访问登录页 -> 根据角色自动跳转至对应首页 -----
  if (to.path === '/login' && token) {
    if (user?.role === 'manager') {
      next('/admin')
    } else if (user?.role === 'boss') {
      next('/owner')
    } else {
      next('/')
    }
    return
  }
  // ----- 4. 管理员用户禁止访问普通用户页面（如首页、搜索、聊天、个人中心） -----
  // 目的是强制管理员进入后台，避免混淆
  if (user?.role === 'manager') {
    if (['/', '/search', '/chat', '/profile'].includes(to.path)) {
      next('/admin')
      return
    }
  }
  // ----- 5. 商户用户禁止访问普通用户页面（同管理员） -----
  if (user?.role === 'boss') {
    if (['/', '/search', '/chat', '/profile'].includes(to.path)) {
      next('/owner')
      return
    }
  }
  // ----- 6. 检查路由元信息中是否指定了允许的角色（roles） -----
  // 例如 /admin 路由 meta.roles = ['manager']
  if (to.meta.roles) {
    if (!user || !to.meta.roles.includes(user.role)) {
      // 根据用户角色重定向到其默认首页
      if (user?.role === 'manager') {
        next('/admin')
      } else if (user?.role === 'boss') {
        next('/owner')
      } else {
        next('/')
      }
      return
    }
  }
  // ----- 7. 所有检查通过，放行 -----
  next()
})
// ======================== 导出路由实例 ========================
export default router