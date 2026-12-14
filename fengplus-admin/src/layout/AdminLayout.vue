<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">🐝</span>
        <div class="brand-text">
          <strong>FengPlus</strong>
          <small>管理后台</small>
        </div>
      </div>

      <nav class="side-nav">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="side-link"
          :class="{ active: isActive(item) }"
        >
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <a href="/" class="visit-link">
          <el-icon><Back /></el-icon>
          <span>进入用户端</span>
        </a>
      </div>
    </aside>

    <div class="main-area">
      <header class="topbar">
        <div>
          <h2>{{ route.meta.title || '管理后台' }}</h2>
          <p>{{ todayText }}</p>
        </div>
        <div class="topbar-right">
          <el-dropdown trigger="click" @command="handleCommand">
            <button type="button" class="user-chip">
              <span class="user-avatar">
                <img v-if="user?.avatarUrl" :src="user.avatarUrl" alt="头像" />
                <span v-else>{{ initial }}</span>
              </span>
              <span class="user-meta">
                <strong>{{ user?.nickname || '管理员' }}</strong>
                <small>@{{ user?.username || '-' }}</small>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="home">进入用户端</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content-area">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { authState, clearAuth, logout } from '@/auth'

const route = useRoute()
const router = useRouter()
const user = computed(() => authState.user)
const initial = computed(() => (user.value?.nickname || 'A').slice(0, 1).toUpperCase())
const todayText = computed(() => {
  const now = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][now.getDay()]
  return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 星期${week}`
})

const navItems = [
  { to: '/dashboard', label: '数据看板', icon: 'Odometer' },
  { to: '/users', label: '用户管理', icon: 'User' },
  { to: '/tasks', label: '任务管理', icon: 'List' },
  { to: '/goods', label: '商品管理', icon: 'Goods' },
  { to: '/orders', label: '兑换订单', icon: 'Tickets' },
  { to: '/ai-usage', label: 'AI 用量', icon: 'DataAnalysis' },
]

function isActive(item) {
  return route.path === item.to || route.path.startsWith(`${item.to}/`)
}

async function handleCommand(command) {
  if (command === 'home') {
    window.location.href = '/'
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('退出后需要重新使用 ShyID 登录，确定退出吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
    await logout()
    router.replace('/login')
  }
}

function handleUnauthorized() {
  clearAuth()
  router.replace('/login')
}

onMounted(() => {
  window.addEventListener('fp-admin:unauthorized', handleUnauthorized)
})

onBeforeUnmount(() => {
  window.removeEventListener('fp-admin:unauthorized', handleUnauthorized)
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
}

.sidebar {
  width: 224px;
  flex-shrink: 0;
  background: var(--sidebar);
  color: #f5ebdc;
  display: flex;
  flex-direction: column;
  padding: 20px 14px 16px;
  position: sticky;
  top: 0;
  height: 100vh;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 2px 6px 22px;
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 22px;
  background: linear-gradient(145deg, #ffd56b, #f2a93b);
  box-shadow: 0 8px 18px rgba(242, 169, 59, 0.28);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-size: 16px;
  letter-spacing: -0.01em;
}

.brand-text small {
  font-size: 11px;
  color: #b8a48d;
  letter-spacing: 0.06em;
}

.side-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}

.side-link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  color: #c9b8a4;
  font-size: 13.5px;
  font-weight: 600;
  transition: background 0.15s ease, color 0.15s ease;
}

.side-link:hover {
  background: var(--sidebar-soft);
  color: #fff7ea;
}

.side-link.active {
  background: linear-gradient(135deg, rgba(242, 169, 59, 0.24), rgba(242, 169, 59, 0.1));
  color: #ffd98a;
}

.sidebar-foot {
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.visit-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border-radius: 12px;
  color: #c9b8a4;
  font-size: 13px;
  font-weight: 600;
}

.visit-link:hover {
  background: var(--sidebar-soft);
  color: #fff7ea;
}

.main-area {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 26px;
  background: rgba(247, 243, 236, 0.88);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--line);
}

.topbar h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 750;
}

.topbar p {
  margin: 2px 0 0;
  font-size: 11.5px;
  color: var(--muted);
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 6px 10px 6px 6px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: var(--surface);
  cursor: pointer;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--amber-soft);
  color: var(--amber-dark);
  display: grid;
  place-items: center;
  font-size: 13px;
  font-weight: 750;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.25;
}

.user-meta strong {
  font-size: 12.5px;
  color: var(--ink);
}

.user-meta small {
  font-size: 10.5px;
  color: var(--muted);
}

.content-area {
  padding: 22px 26px 34px;
  flex: 1;
}

@media (max-width: 900px) {
  .sidebar {
    width: 72px;
    padding: 18px 10px;
    align-items: center;
  }
  .brand-text,
  .side-link span,
  .visit-link span {
    display: none;
  }
  .brand {
    padding: 0 0 18px;
  }
  .side-link,
  .visit-link {
    justify-content: center;
    padding: 11px;
  }
  .content-area {
    padding: 16px;
  }
  .topbar {
    padding: 12px 16px;
  }
}
</style>
