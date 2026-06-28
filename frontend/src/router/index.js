import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Login from '../views/Login.vue'
import ChatView from '../views/ChatView.vue'
import Profile from '../views/Profile.vue'
import Search from '../views/Search.vue'
import Detail from '../views/Detail.vue'
import AdminDashboard from '../views/AdminDashboard.vue'
import OwnerDashboard from '../views/OwnerDashboard.vue'
import NoticeDetail from '../views/NoticeDetail.vue'
import NoticeList from '../views/NoticeList.vue'   // ✅ 新增导入

const routes = [
    { path: '/', component: Home, meta: { requiresAuth: true } },
    { path: '/login', component: Login, meta: { requiresAuth: false } },
    { path: '/chat', component: ChatView, meta: { requiresAuth: true } },
    { path: '/profile', component: Profile, meta: { requiresAuth: true } },
    { path: '/restaurant/:id', component: Detail, meta: { requiresAuth: true } },
    // ✅ 后台管理路由
    { path: '/admin', component: AdminDashboard, meta: { requiresAuth: true, roles: ['manager'] } },
    { path: '/owner', component: OwnerDashboard, meta: { requiresAuth: true, roles: ['boss'] } },
    { path: '/notices', component: NoticeList, meta: { requiresAuth: true } },   // ✅ 新增
    { path: '/notice/:id', component: NoticeDetail, meta: { requiresAuth: true } },
  { path: '/', component: Home, meta: { requiresAuth: true } },
  { path: '/search', component: Search, meta: { requiresAuth: true } },
  { path: '/login', component: Login, meta: { requiresAuth: false } },
  { path: '/chat', component: ChatView, meta: { requiresAuth: true } },
  { path: '/profile', component: Profile, meta: { requiresAuth: true } },
  {
    path: '/restaurant/:id',
    component: Detail,
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// ✅ 路由守卫：登录 + 角色检查
router.beforeEach((to, from, next) => {
    const token = localStorage.getItem('token')
    const userStr = localStorage.getItem('user')
    let user = null
    try {
        if (userStr) user = JSON.parse(userStr)
    } catch {}

    // 需要登录但未登录
    if (to.meta.requiresAuth && !token) {
        next('/login')
        return
    }

    // 已登录访问登录页 → 跳转首页
    if (to.path === '/login' && token) {
        next('/')
        return
    }

    // 检查角色权限
    if (to.meta.roles) {
        if (!user || !to.meta.roles.includes(user.role)) {
            next('/')  // 无权限跳转首页
            return
        }
    }

    next()
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router
