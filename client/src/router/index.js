/**
 * Vue Router 路由配置
 * 定义游客端和后台管理端的所有页面路由
 */
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  // ========== 游客端路由 ==========
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/Home.vue'),
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('@/views/visitor/Chat.vue'),
  },
  {
    path: '/qa',
    name: 'qa',
    component: () => import('@/views/visitor/QA.vue'),
  },
  {
    path: '/spots',
    name: 'spots',
    component: () => import('@/views/visitor/Spots.vue'),
  },
  {
    path: '/spot/:id',
    name: 'spotDetail',
    component: () => import('@/views/visitor/SpotDetail.vue'),
  },
  {
    path: '/recommend',
    name: 'recommend',
    component: () => import('@/views/visitor/Recommend.vue'),
  },

  // ========== 管理后台登录 ==========
  {
    path: '/admin/login',
    name: 'adminLogin',
    component: () => import('@/views/admin/Login.vue'),
  },

  // ========== 管理后台（需登录） ==========
  {
    path: '/admin',
    name: 'admin',
    redirect: '/admin/dashboard',
    component: () => import('@/views/admin/Layout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('@/views/admin/Knowledge.vue'),
      },
      {
        path: 'avatar',
        name: 'avatar',
        component: () => import('@/views/admin/Avatar.vue'),
      },
      {
        path: 'report',
        name: 'report',
        component: () => import('@/views/admin/Report.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

/** 路由守卫 — 管理后台需要登录 */
router.beforeEach((to, from, next) => {
  if (to.matched.some(record => record.meta.requiresAuth)) {
    const token = localStorage.getItem('admin_token')
    if (!token) {
      next('/admin/login')
    } else {
      next()
    }
  } else {
    next()
  }
})

export default router
