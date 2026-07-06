import { createRouter, createWebHistory } from "vue-router";
import Home from "../views/Home.vue";
import Login from "../views/Login.vue";
import ChatView from "../views/ChatView.vue";
import Profile from "../views/Profile.vue";
import Search from "../views/Search.vue";
import Detail from "../views/Detail.vue";
import AdminDashboard from "../views/AdminDashboard.vue";
import OwnerDashboard from "../views/OwnerDashboard.vue";
import NoticeDetail from "../views/NoticeDetail.vue";
import NoticeList from "../views/NoticeList.vue";
import Favorites from "../views/Favorites.vue";
import Reviews from "../views/Reviews.vue";

const routes = [
  { path: "/", component: Home, meta: { requiresAuth: false } },
  { path: "/search", component: Search, meta: { requiresAuth: false } },
  { path: "/login", component: Login, meta: { requiresAuth: false } },
  { path: "/chat", component: ChatView, meta: { requiresAuth: true } },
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

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem("token");
  const userStr = localStorage.getItem("user");
  let user = null;
  try {
    if (userStr) user = JSON.parse(userStr);
  } catch {}

  if (to.meta.requiresAuth && !token) {
    next("/login");
    return;
  }

  if (to.path === "/login" && token) {
    if (user?.role === "manager") {
      next("/admin");
    } else if (user?.role === "boss") {
      next("/owner");
    } else {
      next("/");
    }
    return;
  }

  if (user?.role === "manager") {
    if (["/", "/search", "/chat", "/profile"].includes(to.path)) {
      next("/admin");
      return;
    }
  }

  if (user?.role === "boss") {
    if (["/", "/search", "/chat", "/profile"].includes(to.path)) {
      next("/owner");
      return;
    }
  }

  if (to.meta.roles) {
    if (!user || !to.meta.roles.includes(user.role)) {
      if (user?.role === "manager") {
        next("/admin");
      } else if (user?.role === "boss") {
        next("/owner");
      } else {
        next("/");
      }
      return;
    }
  }

  next();
});

export default router;
