<template>
  <div class="page page-with-nav">
    <header class="hero-header">
      <div>
        <p class="hero-eyebrow">坚持就有小蜜蜂</p>
        <h1 class="hero-title">任务中心</h1>
      </div>
      <router-link to="/points" class="balance-pill">
        <span>🐝</span> {{ balance }} 小蜜蜂
      </router-link>
    </header>

    <section class="streak-banner">
      <div class="streak-left">
        <span class="streak-fire">🔥</span>
        <div>
          <p class="streak-label">当前连续记录</p>
          <p class="streak-value">{{ streakDays }} <small>天</small></p>
        </div>
      </div>
      <div class="streak-foot">
        <p class="streak-tip">每天记录一餐，连续天数会自动累计哦</p>
        <router-link to="/leaderboard" class="leaderboard-entry">
          <span>🏆</span> 排行榜
        </router-link>
      </div>
    </section>

    <div class="section-title-row">
      <h2 class="section-title">全部任务</h2>
      <span class="muted task-count">{{ tasks.length }} 个进行中</span>
    </div>

    <div v-if="loading" class="loading-text">正在加载任务...</div>
    <template v-else-if="tasks.length">
      <article
        v-for="task in tasks"
        :key="task.id"
        class="card task-card"
        :class="{ done: task.completedToday }"
      >
        <div class="task-head">
          <div class="task-icon" :class="`icon-${task.triggerType.toLowerCase()}`">
            {{ triggerIcon(task.triggerType) }}
          </div>
          <div class="task-main">
            <div class="task-title-row">
              <h3>{{ task.name }}</h3>
              <span v-if="task.completedToday" class="done-tag">今日已完成</span>
              <span v-else-if="task.pendingSettlement" class="pending-tag">待结算</span>
            </div>
            <p class="task-desc">{{ describeTask(task) }}</p>
          </div>
        </div>

        <div v-if="task.triggerType === 'STREAK_DAYS'" class="progress-block">
          <div class="progress-head">
            <span>连续 {{ streakDays }} 天 / 目标 {{ task.targetValue }} 天</span>
            <span>已达成 {{ task.totalCompleted }} 次</span>
          </div>
          <div class="progress-track">
            <div class="progress-fill" :style="{ width: `${streakPercent(task)}%` }"></div>
          </div>
        </div>

        <div class="task-foot">
          <span class="reward-chip">🐝 +{{ task.reward }} 小蜜蜂</span>
          <div class="task-meta">
            <span v-if="task.settlementMode === 'DAILY_SETTLEMENT'" class="settlement-chip">次日结算</span>
            <span v-if="task.allowBackfill === false" class="backfill-chip">补录不计奖</span>
            <span class="repeat-text">{{ repeatLabel(task.repeatType) }}</span>
          </div>
        </div>
      </article>
    </template>
    <div v-else class="card empty-block">
      <span class="empty-icon">🗂️</span>
      <strong>暂时没有进行中的任务</strong>
      <span>管理员创建任务后会显示在这里</span>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { fetchBalance, fetchTasks } from '@/api'

const loading = ref(true)
const tasks = ref([])
const streakDays = ref(0)
const balance = ref(0)

const triggerIcons = {
  RECORD_MEAL: '🍽️',
  THREE_MEALS: '🥢',
  MEAL_COMBO: '🍱',
  DAILY_PLAN: '🎯',
  STREAK_DAYS: '🔥',
}

const repeatLabels = {
  DAILY_REPEAT: '每天可重复',
  DAILY_ONCE: '每天一次',
  ONCE: '只可完成一次',
  REPEATABLE: '达到条件后可重复',
}

function triggerIcon(type) {
  return triggerIcons[type] || '🎯'
}

function repeatLabel(type) {
  return repeatLabels[type] || ''
}

function describeTask(task) {
  if (task.triggerType === 'RECORD_MEAL') {
    const meal = {
      BREAKFAST: '早餐',
      LUNCH: '午餐',
      DINNER: '晚餐',
      SNACK: '加餐',
    }[task.mealType]
    return meal ? `记录一次${meal}` : '记录任意一餐'
  }
  if (task.triggerType === 'THREE_MEALS') {
    return '当天记录早餐、午餐和晚餐'
  }
  if (task.triggerType === 'MEAL_COMBO') {
    return describeMealCombo(task.mealRules)
  }
  if (task.triggerType === 'DAILY_PLAN') {
    return `${describeMealCombo(task.mealRules)}；${describeBudget(task.ruleConfig)}`
  }
  if (task.triggerType === 'STREAK_DAYS') {
    return `连续记录达到 ${task.targetValue} 天`
  }
  return ''
}

function describeBudget(config) {
  const budget = Number(config?.dailyLimit)
  const amount = Number(config?.remainingAmount)
  if (!Number.isFinite(budget) || !Number.isFinite(amount)) return '每日预算'
  const operation = {
    GTE: '至少剩余',
    EQ: '正好剩余',
    LTE: '至多剩余',
  }[config.remainingOperator] || '剩余'
  return `预算 ${budget.toFixed(2)} 元，${operation} ${amount.toFixed(2)} 元`
}

function describeMealCombo(ruleMap) {
  const rules = ruleMap || {}
  const groups = { REQUIRED: [], OPTIONAL: [], FORBIDDEN: [] }
  for (const type of ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK']) {
    const rule = rules[type] || 'FORBIDDEN'
    const label = {
      BREAKFAST: '早餐',
      LUNCH: '午餐',
      DINNER: '晚餐',
      SNACK: '加餐',
    }[type]
    ;(groups[rule] || groups.FORBIDDEN).push(label)
  }
  const parts = []
  if (groups.REQUIRED.length) parts.push(`必选：${groups.REQUIRED.join('、')}`)
  if (groups.OPTIONAL.length) parts.push(`可选：${groups.OPTIONAL.join('、')}`)
  if (groups.FORBIDDEN.length) parts.push(`不可选：${groups.FORBIDDEN.join('、')}`)
  return parts.join('；')
}

function streakPercent(task) {
  const target = Number(task.targetValue) || 1
  const current = Number(streakDays.value) || 0
  const remainder = current % target
  const progress = current > 0 && remainder === 0 && task.totalCompleted > 0 ? target : remainder
  return Math.min(100, Math.round((progress / target) * 100))
}

async function load() {
  loading.value = true
  try {
    const [taskData, balanceData] = await Promise.all([fetchTasks(), fetchBalance()])
    tasks.value = taskData.tasks || []
    streakDays.value = taskData.streakDays || 0
    balance.value = balanceData.balance || 0
  } catch (error) {
    showToast(error.message || '加载任务失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.balance-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 7px 12px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 12.5px;
  font-weight: 750;
  white-space: nowrap;
}

.streak-banner {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px;
  border-radius: 22px;
  background:
    radial-gradient(circle at 92% 10%, rgba(255, 255, 255, 0.35), transparent 45%),
    linear-gradient(135deg, #ffd974 0%, #f2a93b 100%);
  color: #3c2a12;
  box-shadow: 0 14px 30px rgba(217, 130, 43, 0.22);
}

.streak-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.streak-fire {
  width: 46px;
  height: 46px;
  border-radius: 15px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.55);
  font-size: 24px;
}

.streak-label {
  margin: 0;
  font-size: 12px;
  font-weight: 650;
  color: #73542b;
}

.streak-value {
  margin: 0;
  font-size: 28px;
  line-height: 1.15;
  font-weight: 850;
  letter-spacing: -0.03em;
}

.streak-value small {
  font-size: 13px;
  font-weight: 650;
}

.streak-tip {
  margin: 0;
  font-size: 12px;
  color: #6d502d;
}

.streak-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.leaderboard-entry {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.58);
  color: #5d3f1b;
  font-size: 12px;
  font-weight: 750;
  white-space: nowrap;
}

.task-count {
  font-size: 12px;
}

.task-card {
  padding: 15px;
  border-radius: 20px;
  box-shadow: none;
  margin-bottom: 10px;
}

.task-card.done {
  background: #fffcf5;
  border-color: #efd6ae;
}

.task-head {
  display: flex;
  gap: 12px;
}

.task-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-size: 22px;
  flex-shrink: 0;
  background: var(--surface-soft);
}

.icon-record_meal { background: #fff0cf; }
.icon-three_meals { background: #ffe5cc; }
.icon-meal_combo { background: #fff3d6; }
.icon-daily_plan { background: #fff0ca; }
.icon-streak_days { background: #ffe9d0; }

.task-main {
  flex: 1;
  min-width: 0;
}

.task-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.task-title-row h3 {
  margin: 0;
  font-size: 15.5px;
  font-weight: 780;
}

.done-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--green-soft);
  color: var(--green);
  font-size: 11px;
  font-weight: 750;
  white-space: nowrap;
}

.pending-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--blue-soft);
  color: var(--blue);
  font-size: 11px;
  font-weight: 750;
  white-space: nowrap;
}

.task-desc {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: var(--muted);
}

.progress-block {
  margin-top: 12px;
}

.progress-head {
  display: flex;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--muted);
  margin-bottom: 5px;
  font-variant-numeric: tabular-nums;
}

.progress-track {
  height: 7px;
  border-radius: 999px;
  background: #f3e6d3;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #f6be58, #d9822b);
  transition: width 0.3s ease;
}

.task-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 13px;
  padding-top: 11px;
  border-top: 1px dashed var(--line);
}

.reward-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 12.5px;
  font-weight: 750;
}

.repeat-text {
  font-size: 11.5px;
  color: var(--muted);
}

.task-meta {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 5px;
}

.settlement-chip,
.backfill-chip {
  padding: 2px 7px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 650;
  white-space: nowrap;
}

.settlement-chip {
  background: var(--blue-soft);
  color: var(--blue);
}

.backfill-chip {
  background: var(--rose-soft);
  color: var(--rose);
}

.loading-text {
  text-align: center;
  padding: 34px;
  color: var(--muted);
}
</style>
