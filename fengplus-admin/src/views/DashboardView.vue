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

    <el-tabs v-model="activeTab" class="dashboard-tabs">
      <el-tab-pane label="数据概览" name="overview">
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
      </el-tab-pane>
      <el-tab-pane label="AI 用量" name="ai">
        <AiUsageView embedded />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchDashboard } from '@/api'
import AiUsageView from './AiUsageView.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const activeTab = ref(route.query.tab === 'ai' ? 'ai' : 'overview')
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

watch(() => route.query.tab, (tab) => {
  activeTab.value = tab === 'ai' ? 'ai' : 'overview'
})

watch(activeTab, (tab) => {
  router.replace({ query: { ...route.query, tab: tab === 'ai' ? 'ai' : undefined } })
})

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

.dashboard-tabs {
  --el-tabs-header-height: 48px;
}

.dashboard-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}
</style>
