<template>
  <nav class="bottom-nav">
    <router-link
      v-for="item in items"
      :key="item.to"
      :to="item.to"
      class="nav-item"
      :class="{ active: isActive(item) }"
    >
      <span class="nav-icon-wrap">
        <van-icon :name="item.icon" />
      </span>
      <span>{{ item.label }}</span>
    </router-link>
  </nav>
</template>

<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()

const items = [
  { to: '/', label: '今日', icon: 'home-o', match: (p) => p === '/' },
  { to: '/history', label: '历史', icon: 'calendar-o', match: (p) => p.startsWith('/history') },
  { to: '/tasks', label: '任务', icon: 'todo-list-o', match: (p) => p.startsWith('/tasks') },
  { to: '/shop', label: '商城', icon: 'shop-o', match: (p) => p.startsWith('/shop') },
  { to: '/profile', label: '我的', icon: 'user-o', match: (p) => p.startsWith('/profile') || p.startsWith('/points') },
]

function isActive(item) {
  return item.match(route.path)
}
</script>

<style scoped>
.bottom-nav {
  position: fixed;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  z-index: 50;
  width: 100%;
  max-width: 480px;
  display: flex;
  justify-content: space-around;
  align-items: stretch;
  padding: 8px 10px calc(8px + env(safe-area-inset-bottom, 0px));
  background: rgba(255, 252, 245, 0.94);
  backdrop-filter: blur(16px);
  border-top: 1px solid var(--line);
}

.nav-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 4px 0;
  color: #9a8875;
  font-size: 11px;
  font-weight: 650;
  transition: color 0.15s ease;
}

.nav-icon-wrap {
  width: 42px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: 999px;
  font-size: 20px;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.nav-item.active {
  color: var(--amber-dark);
}

.nav-item.active .nav-icon-wrap {
  background: var(--surface-warm);
  color: var(--amber-dark);
  transform: translateY(-1px);
}
</style>
