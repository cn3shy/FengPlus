import { createRouter, createWebHistory } from 'vue-router'
import { authState, loadAuth } from '@/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true },
  },
  {
    path: '/forbidden',
    name: 'forbidden',
    component: () => import('@/views/ForbiddenView.vue'),
  },
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '数据看板' } },
      { path: 'users', name: 'users', component: () => import('@/views/UsersView.vue'), meta: { title: '用户管理' } },
      { path: 'tasks', name: 'tasks', component: () => import('@/views/TasksView.vue'), meta: { title: '任务管理' } },
      { path: 'goods', name: 'goods', component: () => import('@/views/GoodsView.vue'), meta: { title: '商品管理' } },
      { path: 'orders', name: 'orders', component: () => import('@/views/OrdersView.vue'), meta: { title: '兑换订单' } },
      { path: 'settings', name: 'settings', component: () => import('@/views/SettingsView.vue'), meta: { title: '设置' } },
    ],
  },
  { path: '/gacha', redirect: { name: 'settings', query: { tab: 'gacha' } } },
  { path: '/ai-usage', redirect: { name: 'dashboard', query: { tab: 'ai' } } },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({
  history: createWebHistory('/admin/'),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  await loadAuth()
  const user = authState.user
  if (to.meta.public) {
    if (user?.isAdmin) return { name: 'dashboard' }
    if (user) return { name: 'forbidden' }
    return true
  }
  if (!user) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (!user.isAdmin) {
    return to.name === 'forbidden' ? true : { name: 'forbidden' }
  }
  if (to.name === 'forbidden') {
    return { name: 'dashboard' }
  }
  return true
})

export default router
