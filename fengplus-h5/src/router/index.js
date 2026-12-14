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
    path: '/',
    name: 'home',
    component: () => import('@/views/HomeView.vue'),
    meta: { showTab: true },
  },
  {
    path: '/meal/new',
    name: 'meal-new',
    component: () => import('@/views/MealEditView.vue'),
  },
  {
    path: '/meal/:id/edit',
    name: 'meal-edit',
    component: () => import('@/views/MealEditView.vue'),
  },
  {
    path: '/history',
    name: 'history',
    component: () => import('@/views/HistoryView.vue'),
    meta: { showTab: true },
  },
  {
    path: '/stats',
    name: 'stats',
    component: () => import('@/views/StatsView.vue'),
  },
  {
    path: '/tasks',
    name: 'tasks',
    component: () => import('@/views/TasksView.vue'),
    meta: { showTab: true },
  },
  {
    path: '/shop',
    name: 'shop',
    component: () => import('@/views/ShopView.vue'),
    meta: { showTab: true },
  },
  {
    path: '/shop/orders',
    name: 'exchange-orders',
    component: () => import('@/views/ExchangeRecordsView.vue'),
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { showTab: true },
  },
  {
    path: '/points',
    name: 'points',
    component: () => import('@/views/PointsLogsView.vue'),
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  if (to.meta.public) {
    await loadAuth()
    if (authState.user) {
      return { name: 'home' }
    }
    return true
  }
  await loadAuth()
  if (!authState.user) {
    const query = {}
    if (to.query.authError) {
      query.authError = to.query.authError
      query.redirect = to.path
    } else {
      query.redirect = to.fullPath
    }
    return { name: 'login', query }
  }
  return true
})

export default router
