<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>数据看板</h1>
        <p>查看用户和用餐记录的整体情况，以及今天的热量与消费汇总。</p>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>
        刷新数据
      </el-button>
    </div>

    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />

    <div class="stats-grid" v-loading="loading">
      <article class="stat-card">
        <span class="stat-icon" style="background: #fff1d6">👥</span>
        <div>
          <p class="stat-label">用户总数</p>
          <p class="stat-value">{{ data.userCount }}<small>人</small></p>
          <p class="stat-sub">全部注册用户</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #ffe8dd">🍽️</span>
        <div>
          <p class="stat-label">累计用餐记录</p>
          <p class="stat-value">{{ data.mealCount }}<small>条</small></p>
          <p class="stat-sub">所有用户保存的三餐记录</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #fff5cc">📅</span>
        <div>
          <p class="stat-label">今日用餐记录</p>
          <p class="stat-value">{{ data.todayMealCount }}<small>条</small></p>
          <p class="stat-sub">今天用户记录的餐次</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #ffe9d0">🔥</span>
        <div>
          <p class="stat-label">今日热量汇总</p>
          <p class="stat-value">{{ data.todayCalorie }}<small>千卡</small></p>
          <p class="stat-sub">今日所有记录的热量合计</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #e9f2e9">💰</span>
        <div>
          <p class="stat-label">今日消费汇总</p>
          <p class="stat-value">{{ yuan(data.todayCost) }}</p>
          <p class="stat-sub">今日所有记录的金额合计</p>
        </div>
      </article>
    </div>

    <section class="panel quick-panel">
      <div>
        <h3>常用管理入口</h3>
        <p>快速前往各个管理模块处理日常事务。</p>
      </div>
      <div class="quick-links">
        <router-link to="/users" class="quick-link">
          <span>👤</span>用户管理
        </router-link>
        <router-link to="/tasks" class="quick-link">
          <span>🎯</span>任务管理
        </router-link>
        <router-link to="/goods" class="quick-link">
          <span>🎁</span>商品管理
        </router-link>
        <router-link to="/orders" class="quick-link">
          <span>🧾</span>兑换订单
        </router-link>
        <router-link to="/ai-usage" class="quick-link">
          <span>✨</span>AI 用量
        </router-link>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { fetchDashboard } from '@/api'

const loading = ref(false)
const errorMessage = ref('')
const data = reactive({
  userCount: 0,
  mealCount: 0,
  todayMealCount: 0,
  todayCalorie: 0,
  todayCost: 0,
})

function yuan(value) {
  return `¥${Number(value || 0).toFixed(2)}`
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await fetchDashboard()
    Object.assign(data, result)
  } catch (error) {
    errorMessage.value = error.message || '加载数据看板失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: 14px;
}

.quick-panel {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.quick-panel h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 750;
}

.quick-panel p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12.5px;
}

.quick-links {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.quick-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 9px 14px;
  border-radius: 12px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
  font-size: 13px;
  font-weight: 650;
  color: var(--ink-soft);
  transition: all 0.15s ease;
}

.quick-link:hover {
  background: var(--amber-soft);
  border-color: #f0ca97;
  color: var(--amber-dark);
}
</style>
