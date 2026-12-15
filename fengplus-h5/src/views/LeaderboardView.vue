<template>
  <div class="page-subpage leaderboard-page">
    <PageNav title="小蜜蜂排行榜" />

    <div class="page leaderboard-content">
      <section class="leaderboard-hero">
        <div>
          <p class="hero-label">普通用户实时榜</p>
          <h2>小蜜蜂排行榜</h2>
          <p class="hero-desc">按当前可用小蜜蜂余额排序，管理员与停用账号不参与排名。</p>
        </div>
        <span class="hero-icon">🏆</span>
      </section>

      <div class="section-title-row">
        <h2 class="section-title">前 50 名</h2>
        <span class="muted total-text">{{ totalUsers }} 位普通用户</span>
      </div>

      <div v-if="loading" class="card loading-card">正在更新排行榜...</div>
      <template v-else-if="items.length">
        <article
          v-for="item in items"
          :key="item.userId"
          class="card rank-item"
          :class="{ mine: me && item.userId === me.userId, ['top-' + item.rank]: item.rank <= 3 }"
        >
          <span class="rank-number">{{ rankText(item.rank) }}</span>
          <span class="avatar">
            <img v-if="item.avatarUrl" :src="item.avatarUrl" :alt="item.nickname" />
            <span v-else>{{ initial(item.nickname) }}</span>
          </span>
          <div class="rank-user">
            <strong>{{ item.nickname }}</strong>
            <span v-if="me && item.userId === me.userId" class="mine-label">我</span>
          </div>
          <span class="rank-balance"><b>{{ item.balance }}</b> 小蜜蜂</span>
        </article>
      </template>
      <div v-else class="card empty-block">
        <span class="empty-icon">🐝</span>
        <strong>暂时还没有普通用户上榜</strong>
        <span>记录餐食完成任务，就能积攒小蜜蜂</span>
      </div>

      <section v-if="me" class="my-rank-card">
        <div>
          <span class="my-rank-label">我的排名</span>
          <strong>第 {{ me.rank }} 名</strong>
        </div>
        <div class="my-rank-balance">
          <span>当前余额</span>
          <strong>🐝 {{ me.balance }}</strong>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { showToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import { fetchLeaderboard } from '@/api'

const loading = ref(true)
const items = ref([])
const me = ref(null)
const totalUsers = ref(0)

function rankText(rank) {
  if (rank === 1) return '🥇'
  if (rank === 2) return '🥈'
  if (rank === 3) return '🥉'
  return rank
}

function initial(name) {
  return (name || '用').trim().slice(0, 1).toUpperCase()
}

async function load() {
  loading.value = true
  try {
    const data = await fetchLeaderboard()
    items.value = data.items || []
    me.value = data.me || null
    totalUsers.value = data.totalUsers || 0
  } catch (error) {
    showToast(error.message || '加载排行榜失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.leaderboard-content {
  padding-top: 12px;
}

.leaderboard-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 18px;
  border-radius: 24px;
  color: #3c2a12;
  background:
    radial-gradient(circle at 90% 8%, rgba(255, 255, 255, 0.45), transparent 42%),
    linear-gradient(135deg, #ffe08a 0%, #f2a93b 100%);
  box-shadow: 0 14px 30px rgba(217, 130, 43, 0.22);
}

.hero-label {
  margin: 0;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #73542b;
}

.leaderboard-hero h2 {
  margin: 5px 0 4px;
  font-size: 23px;
  line-height: 1.2;
}

.hero-desc {
  margin: 0;
  max-width: 260px;
  font-size: 12px;
  line-height: 1.55;
  color: #6d502d;
}

.hero-icon {
  width: 54px;
  height: 54px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.55);
  font-size: 28px;
  flex-shrink: 0;
}

.total-text {
  font-size: 12px;
}

.loading-card {
  text-align: center;
  padding: 34px;
  color: var(--muted);
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 11px;
  margin-bottom: 9px;
  padding: 12px 13px;
  border-radius: 17px;
  box-shadow: none;
}

.rank-item.top-1 {
  background: linear-gradient(135deg, #fffaf0, #fff0c8);
  border-color: #efcd83;
}

.rank-item.top-2 {
  background: #fffdf9;
  border-color: #dfcfb6;
}

.rank-item.top-3 {
  background: #fffaf5;
  border-color: #e9c6a7;
}

.rank-item.mine {
  box-shadow: 0 0 0 1px rgba(217, 130, 43, 0.35);
}

.rank-number {
  width: 30px;
  text-align: center;
  font-size: 15px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  color: var(--muted);
  flex-shrink: 0;
}

.top-1 .rank-number,
.top-2 .rank-number,
.top-3 .rank-number {
  font-size: 21px;
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  overflow: hidden;
  display: grid;
  place-items: center;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 14px;
  font-weight: 800;
  flex-shrink: 0;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.rank-user {
  min-width: 0;
  flex: 1;
  display: flex;
  align-items: center;
  gap: 6px;
}

.rank-user strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
}

.mine-label {
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 10px;
  font-weight: 750;
}

.rank-balance {
  font-size: 11px;
  color: var(--muted);
  white-space: nowrap;
}

.rank-balance b {
  font-size: 16px;
  color: var(--amber-dark);
  font-variant-numeric: tabular-nums;
}

.my-rank-card {
  position: sticky;
  bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  padding: 15px 17px;
  border-radius: 20px;
  background: #352719;
  color: #fff9ed;
  box-shadow: var(--shadow-float);
}

.my-rank-card > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.my-rank-label,
.my-rank-balance span {
  font-size: 11px;
  color: #d9c5a8;
}

.my-rank-card strong {
  font-size: 17px;
}

.my-rank-balance {
  align-items: flex-end;
}
</style>
