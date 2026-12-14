<template>
  <div class="page page-with-nav">
    <header class="hero-header">
      <div>
        <p class="hero-eyebrow">个人中心</p>
        <h1 class="hero-title">我的</h1>
      </div>
    </header>

    <section class="profile-card card">
      <div class="avatar-wrap">
        <img v-if="user?.avatarUrl" :src="user.avatarUrl" alt="头像" />
        <span v-else>{{ initial }}</span>
      </div>
      <div class="profile-info">
        <div class="name-row">
          <h2>{{ user?.nickname || 'FengPlus 用户' }}</h2>
          <span v-if="user?.isAdmin" class="admin-tag">管理员</span>
        </div>
        <p class="username">@{{ user?.username || '-' }}</p>
        <p v-if="user?.email" class="email">{{ user.email }}</p>
      </div>
    </section>

    <section class="points-card">
      <div class="points-top">
        <div>
          <p class="points-label">我的小蜜蜂</p>
          <p class="points-value">{{ balance }} <small>只</small></p>
        </div>
        <span class="points-bee">🐝</span>
      </div>
      <div class="points-foot">
        <span>连续记录 {{ user?.streakDays ?? 0 }} 天</span>
        <router-link to="/points">查看收支明细 <van-icon name="arrow" /></router-link>
      </div>
    </section>

    <section class="card menu-card">
      <router-link to="/points" class="menu-item">
        <span class="menu-icon icon-honey">🐝</span>
        <span class="menu-text">收支明细</span>
        <van-icon name="arrow" class="menu-arrow" />
      </router-link>
      <router-link to="/tasks" class="menu-item">
        <span class="menu-icon icon-task">🎯</span>
        <span class="menu-text">任务中心</span>
        <van-icon name="arrow" class="menu-arrow" />
      </router-link>
      <router-link to="/stats" class="menu-item">
        <span class="menu-icon icon-stats">📊</span>
        <span class="menu-text">数据统计</span>
        <van-icon name="arrow" class="menu-arrow" />
      </router-link>
      <router-link to="/history" class="menu-item">
        <span class="menu-icon icon-history">📅</span>
        <span class="menu-text">记录历史</span>
        <van-icon name="arrow" class="menu-arrow" />
      </router-link>
      <router-link to="/shop/orders" class="menu-item">
        <span class="menu-icon icon-order">🧾</span>
        <span class="menu-text">兑换记录</span>
        <van-icon name="arrow" class="menu-arrow" />
      </router-link>
      <a v-if="user?.isAdmin" href="/admin/" class="menu-item">
        <span class="menu-icon icon-admin">🛠️</span>
        <span class="menu-text">进入管理端</span>
        <van-icon name="arrow" class="menu-arrow" />
      </a>
    </section>

    <button type="button" class="logout-btn" @click="confirmLogout">
      退出登录
    </button>
    <p class="version-text">FengPlus · 好好吃饭</p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { fetchBalance } from '@/api'
import { authState, loadAuth, logout } from '@/auth'

const router = useRouter()
const balance = ref(0)
const user = computed(() => authState.user)
const initial = computed(() => (user.value?.nickname || 'F').slice(0, 1).toUpperCase())

async function loadBalance() {
  try {
    const data = await fetchBalance()
    balance.value = data.balance || 0
  } catch {
    balance.value = 0
  }
}

async function confirmLogout() {
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '退出后需要重新使用 ShyID 登录，确定退出吗？',
      confirmButtonText: '退出',
      confirmButtonColor: '#d36a5a',
    })
  } catch {
    return
  }
  await logout()
  showToast('已退出登录')
  router.replace('/login')
}

onMounted(async () => {
  await Promise.all([loadBalance(), loadAuth(true)])
})
</script>

<style scoped>
.profile-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border-radius: 22px;
  box-shadow: none;
}

.avatar-wrap {
  width: 62px;
  height: 62px;
  border-radius: 20px;
  overflow: hidden;
  background: var(--surface-warm);
  display: grid;
  place-items: center;
  font-size: 24px;
  font-weight: 800;
  color: var(--amber-dark);
  flex-shrink: 0;
}

.avatar-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-info {
  min-width: 0;
  flex: 1;
}

.name-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.name-row h2 {
  margin: 0;
  font-size: 19px;
  font-weight: 800;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 10.5px;
  font-weight: 750;
  flex-shrink: 0;
}

.username {
  margin: 2px 0 0;
  font-size: 12.5px;
  color: var(--muted);
}

.email {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.points-card {
  margin-top: 12px;
  padding: 18px;
  border-radius: 22px;
  color: #fffaf0;
  background: linear-gradient(135deg, #3f2d18 0%, #6d4a22 60%, #9a6a2f 100%);
  box-shadow: 0 16px 34px rgba(63, 45, 24, 0.24);
}

.points-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.points-label {
  margin: 0;
  font-size: 12px;
  opacity: 0.8;
  font-weight: 650;
  letter-spacing: 0.04em;
}

.points-value {
  margin: 4px 0 0;
  font-size: 36px;
  line-height: 1.1;
  font-weight: 850;
  letter-spacing: -0.03em;
}

.points-value small {
  font-size: 13px;
  font-weight: 650;
  opacity: 0.85;
}

.points-bee {
  width: 52px;
  height: 52px;
  border-radius: 17px;
  display: grid;
  place-items: center;
  background: rgba(255, 213, 107, 0.2);
  font-size: 28px;
}

.points-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.16);
  font-size: 12px;
  color: rgba(255, 250, 240, 0.82);
}

.points-foot a {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: #ffd98a;
  font-weight: 700;
}

.menu-card {
  margin-top: 12px;
  padding: 4px 14px;
  border-radius: 20px;
  box-shadow: none;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 0;
}

.menu-item + .menu-item {
  border-top: 1px solid var(--line);
}

.menu-icon {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 17px;
  flex-shrink: 0;
}

.icon-honey { background: #fff3cc; }
.icon-task { background: #ffe9d2; }
.icon-stats { background: #e9f2e9; }
.icon-history { background: #eaf1f8; }
.icon-order { background: #f4ebf5; }
.icon-admin { background: #f0ece7; }

.menu-text {
  flex: 1;
  font-size: 14.5px;
  font-weight: 650;
}

.menu-arrow {
  color: #c8b59e;
  font-size: 14px;
}

.logout-btn {
  width: 100%;
  margin-top: 16px;
  padding: 13px;
  border-radius: 16px;
  border: 1px solid #f0cfc9;
  background: var(--rose-soft);
  color: #b55345;
  font-size: 14.5px;
  font-weight: 700;
}

.version-text {
  text-align: center;
  color: #b6a48f;
  font-size: 11px;
  margin: 14px 0 0;
}
</style>
