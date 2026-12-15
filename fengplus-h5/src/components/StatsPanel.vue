<template>
  <div class="stats-content">
    <div class="period-tabs" role="tablist" aria-label="统计周期">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          role="tab"
          :aria-selected="period === tab.value"
          :class="{ active: period === tab.value }"
          @click="switchPeriod(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="period-nav">
        <button type="button" aria-label="上一个周期" @click="shiftPeriod(-1)">
          <van-icon name="arrow-left" />
        </button>
        <span class="period-label">{{ periodLabel }}</span>
        <button type="button" aria-label="下一个周期" :disabled="isNextDisabled" @click="shiftPeriod(1)">
          <van-icon name="arrow" />
        </button>
      </div>

      <div v-if="loading" class="loading-text">正在加载统计数据...</div>
      <template v-else-if="stats">
        <section class="tile-grid" aria-label="汇总数据">
          <article class="stat-tile">
            <span class="tile-icon kcal-icon">🔥</span>
            <div>
              <p class="tile-label">总热量</p>
              <p class="tile-value">{{ formatInt(stats.totalCalorie) }}<small>千卡</small></p>
            </div>
          </article>
          <article class="stat-tile">
            <span class="tile-icon cost-icon">💰</span>
            <div>
              <p class="tile-label">总消费</p>
              <p class="tile-value">{{ yuan(stats.totalCost) }}</p>
            </div>
          </article>
          <article class="stat-tile">
            <span class="tile-icon meal-icon">🍽️</span>
            <div>
              <p class="tile-label">记录餐次</p>
              <p class="tile-value">{{ stats.mealCount }}<small>餐</small></p>
            </div>
          </article>
          <article class="stat-tile">
            <span class="tile-icon streak-icon">🐝</span>
            <div>
              <p class="tile-label">连续记录</p>
              <p class="tile-value">{{ stats.streakDays }}<small>天</small></p>
            </div>
          </article>
        </section>

        <template v-if="period === 'daily'">
          <section class="card chart-card">
            <div class="chart-head">
              <h2>各餐热量分布</h2>
              <span>千卡 / 元</span>
            </div>
            <div v-if="hasDailyData" class="meal-breakdown">
              <div v-for="row in mealRows" :key="row.mealType" class="breakdown-row">
                <div class="breakdown-top">
                  <span class="breakdown-name">
                    <i class="meal-emoji">{{ row.icon }}</i>{{ row.label }}
                  </span>
                  <span class="breakdown-value">{{ row.calorie }} 千卡 · {{ yuan(row.cost) }}</span>
                </div>
                <div class="breakdown-bar-track" role="img" :aria-label="`${row.label}热量 ${row.calorie} 千卡`">
                  <div class="breakdown-bar" :style="{ width: `${row.percent}%` }"></div>
                </div>
                <span class="breakdown-count">{{ row.mealCount }} 餐</span>
              </div>
            </div>
            <div v-else class="chart-empty">这一天还没有用餐记录</div>
          </section>
        </template>

        <template v-else>
          <section class="card chart-card">
            <div class="chart-head">
              <h2>每日热量</h2>
              <span>千卡</span>
            </div>
            <div v-if="activeDay" class="chart-detail" role="status">
              <strong>{{ shortDate(activeDay.date) }}</strong>
              <span>{{ activeDay.calorie }} 千卡 · {{ yuan(activeDay.cost) }} · {{ activeDay.mealCount }} 餐</span>
            </div>
            <div v-else class="chart-detail hint">轻点柱状图查看某天明细</div>
            <div v-if="maxCalorie > 0" class="bar-chart" role="img" :aria-label="`每日热量柱状图，最高 ${maxCalorie} 千卡`">
              <div class="bar-y-max">{{ maxCalorie }}</div>
              <div class="bars-row">
                <button
                  v-for="(day, index) in chartDays"
                  :key="day.date"
                  type="button"
                  class="bar-hit"
                  :aria-label="`${shortDate(day.date)}，${day.calorie} 千卡`"
                  @click="activeIndex = activeIndex === index ? -1 : index"
                >
                  <span
                    class="bar-fill kcal-bar"
                    :class="{ active: activeIndex === index }"
                    :style="{ height: barHeight(day.calorie, maxCalorie) }"
                  ></span>
                </button>
              </div>
              <div class="bars-labels" aria-hidden="true">
                <span v-for="(day, index) in chartDays" :key="day.date">
                  {{ shouldShowLabel(index, chartDays.length) ? dayLabel(day.date) : '' }}
                </span>
              </div>
            </div>
            <div v-else class="chart-empty">这一周期还没有用餐记录</div>
          </section>

          <section class="card chart-card">
            <div class="chart-head">
              <h2>每日消费</h2>
              <span>元</span>
            </div>
            <div v-if="activeDay" class="chart-detail" role="status">
              <strong>{{ shortDate(activeDay.date) }}</strong>
              <span>{{ yuan(activeDay.cost) }} · {{ activeDay.calorie }} 千卡 · {{ activeDay.mealCount }} 餐</span>
            </div>
            <div v-else class="chart-detail hint">轻点柱状图查看某天明细</div>
            <div v-if="maxCost > 0" class="bar-chart" role="img" :aria-label="`每日消费柱状图，最高 ${formatMoney(maxCost)} 元`">
              <div class="bar-y-max">{{ formatMoney(maxCost) }}</div>
              <div class="bars-row">
                <button
                  v-for="(day, index) in chartDays"
                  :key="day.date"
                  type="button"
                  class="bar-hit"
                  :aria-label="`${shortDate(day.date)}，${formatMoney(day.cost)} 元`"
                  @click="activeIndex = activeIndex === index ? -1 : index"
                >
                  <span
                    class="bar-fill cost-bar"
                    :class="{ active: activeIndex === index }"
                    :style="{ height: barHeight(Number(day.cost), maxCost) }"
                  ></span>
                </button>
              </div>
              <div class="bars-labels" aria-hidden="true">
                <span v-for="(day, index) in chartDays" :key="day.date">
                  {{ shouldShowLabel(index, chartDays.length) ? dayLabel(day.date) : '' }}
                </span>
              </div>
            </div>
            <div v-else class="chart-empty">这一周期还没有用餐记录</div>
          </section>

          <details v-if="daysWithData.length" class="card table-card">
            <summary>查看每日明细（{{ daysWithData.length }} 天有记录）</summary>
            <table>
              <thead>
                <tr>
                  <th>日期</th>
                  <th>热量</th>
                  <th>消费</th>
                  <th>餐次</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="day in daysWithData" :key="day.date">
                  <td>{{ shortDate(day.date) }}</td>
                  <td>{{ day.calorie }} 千卡</td>
                  <td>{{ yuan(day.cost) }}</td>
                  <td>{{ day.mealCount }} 餐</td>
                </tr>
              </tbody>
            </table>
          </details>
        </template>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { showToast } from 'vant'
import { fetchDailyStats, fetchMonthlyStats, fetchWeeklyStats } from '@/api'
import {
  MEAL_TYPES,
  MEAL_TYPE_MAP,
  formatDateCN,
  formatMoney,
  formatTime,
  pad2,
  parseDateLocal,
  toDateString,
  todayString,
  yuan,
} from '@/utils'

const tabs = [
  { value: 'daily', label: '日' },
  { value: 'weekly', label: '周' },
  { value: 'monthly', label: '月' },
]

const period = ref('daily')
const anchorDate = ref(todayString())
const loading = ref(false)
const stats = ref(null)
const activeIndex = ref(-1)
let loadRequestId = 0

const today = todayString()

const periodLabel = computed(() => {
  if (period.value === 'daily') return formatDateCN(anchorDate.value)
  if (period.value === 'weekly' && stats.value?.startDate) {
    return `${monthDay(stats.value.startDate)} - ${monthDay(stats.value.endDate)}`
  }
  if (period.value === 'monthly' && stats.value?.month) {
    const [year, month] = stats.value.month.split('-')
    return `${year}年${Number(month)}月`
  }
  return formatDateCN(anchorDate.value)
})

const isNextDisabled = computed(() => {
  if (period.value === 'daily') return anchorDate.value >= today
  if (period.value === 'weekly') {
    const end = stats.value?.endDate
    return end ? end >= today : false
  }
  if (period.value === 'monthly') {
    const month = stats.value?.month || anchorDate.value.slice(0, 7)
    return month >= today.slice(0, 7)
  }
  return false
})

const hasDailyData = computed(() => (stats.value?.mealTypes || []).length > 0)

const mealRows = computed(() => {
  const map = new Map((stats.value?.mealTypes || []).map((row) => [row.mealType, row]))
  const max = Math.max(1, ...(stats.value?.mealTypes || []).map((row) => Number(row.calorie) || 0))
  return MEAL_TYPES.filter((type) => map.has(type.value)).map((type) => {
    const row = map.get(type.value)
    const calorie = Number(row.calorie) || 0
    return {
      mealType: type.value,
      label: type.label,
      icon: type.icon,
      calorie,
      cost: row.cost,
      mealCount: row.mealCount,
      percent: Math.max(4, Math.round((calorie / max) * 100)),
    }
  })
})

const chartDays = computed(() => stats.value?.days || [])
const daysWithData = computed(() => chartDays.value.filter((day) => day.mealCount > 0))
const maxCalorie = computed(() =>
  Math.max(0, ...chartDays.value.map((day) => Number(day.calorie) || 0)),
)
const maxCost = computed(() =>
  Math.max(0, ...chartDays.value.map((day) => Number(day.cost) || 0)),
)
const activeDay = computed(() => {
  if (activeIndex.value < 0) return null
  return chartDays.value[activeIndex.value] || null
})

function barHeight(value, max) {
  if (!max || !value) return '2px'
  const percent = Math.max(4, Math.round((Number(value) / max) * 100))
  return `${percent}%`
}

function shouldShowLabel(index, total) {
  if (total <= 7) return true
  if (index === 0 || index === total - 1) return true
  const dayNumber = index + 1
  return dayNumber % 5 === 0
}

function dayLabel(date) {
  if (period.value === 'weekly') {
    return ['周一', '周二', '周三', '周四', '周五', '周六', '周日'][new Date(parseDateLocal(date)).getDay() === 0 ? 6 : new Date(parseDateLocal(date)).getDay() - 1]
  }
  return String(Number(date.slice(8, 10)))
}

function shortDate(date) {
  if (!date) return ''
  const parsed = parseDateLocal(date)
  return `${parsed.getMonth() + 1}月${parsed.getDate()}日`
}

function monthDay(date) {
  const parsed = parseDateLocal(date)
  return `${parsed.getMonth() + 1}月${parsed.getDate()}日`
}

function formatInt(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

async function load() {
  const requestId = ++loadRequestId
  loading.value = true
  activeIndex.value = -1
  try {
    const currentPeriod = period.value
    let data
    if (currentPeriod === 'daily') {
      data = await fetchDailyStats(anchorDate.value)
    } else if (currentPeriod === 'weekly') {
      data = await fetchWeeklyStats(anchorDate.value)
    } else {
      data = await fetchMonthlyStats(anchorDate.value.slice(0, 7))
    }
    if (requestId !== loadRequestId) {
      return
    }
    stats.value = data
  } catch (error) {
    if (requestId !== loadRequestId) {
      return
    }
    stats.value = null
    showToast(error.message || '加载统计数据失败')
  } finally {
    if (requestId === loadRequestId) {
      loading.value = false
    }
  }
}

function switchPeriod(value) {
  if (period.value === value) return
  period.value = value
  load()
}

function shiftPeriod(delta) {
  const date = parseDateLocal(anchorDate.value)
  if (period.value === 'daily') {
    date.setDate(date.getDate() + delta)
  } else if (period.value === 'weekly') {
    date.setDate(date.getDate() + delta * 7)
  } else {
    date.setDate(1)
    date.setMonth(date.getMonth() + delta)
  }
  const next = toDateString(date)
  if (next > today) return
  if (period.value === 'monthly' && next.slice(0, 7) > today.slice(0, 7)) return
  anchorDate.value = next
  load()
}

watch(period, () => {
  activeIndex.value = -1
})

onMounted(load)
</script>

<style scoped>
.stats-content {
  padding-top: 0;
}

.period-tabs {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 4px;
  padding: 4px;
  border-radius: 15px;
  background: #f4e7d3;
  margin-bottom: 12px;
}

.period-tabs button {
  border: 0;
  background: transparent;
  padding: 8px 0;
  border-radius: 12px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--muted);
}

.period-tabs button.active {
  background: var(--surface);
  color: var(--amber-dark);
  box-shadow: 0 3px 10px rgba(96, 63, 22, 0.1);
}

.period-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 4px 14px;
}

.period-nav button {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--ink-soft);
  display: grid;
  place-items: center;
}

.period-nav button:disabled {
  opacity: 0.35;
}

.period-label {
  font-size: 15px;
  font-weight: 750;
}

.loading-text {
  padding: 40px 0;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
}

.tile-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 12px;
}

.stat-tile {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 12px;
  border-radius: 18px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: 0 6px 18px rgba(96, 63, 22, 0.05);
}

.tile-icon {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
  flex-shrink: 0;
}

.kcal-icon { background: #fff1d6; }
.cost-icon { background: #e9f2e9; }
.meal-icon { background: #ffe8dd; }
.streak-icon { background: #fff5cc; }

.tile-label {
  margin: 0;
  font-size: 11.5px;
  color: var(--muted);
  font-weight: 650;
}

.tile-value {
  margin: 1px 0 0;
  font-size: 19px;
  font-weight: 820;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
  line-height: 1.25;
}

.tile-value small {
  margin-left: 3px;
  font-size: 10.5px;
  font-weight: 650;
  color: var(--muted);
}

.chart-card {
  padding: 16px 14px 14px;
  border-radius: 20px;
  margin-bottom: 12px;
  box-shadow: none;
}

.chart-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 12px;
}

.chart-head h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 750;
}

.chart-head span {
  font-size: 11.5px;
  color: var(--muted);
}

.chart-detail {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 32px;
  padding: 6px 10px;
  border-radius: 10px;
  background: var(--surface-soft);
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--ink-soft);
  font-variant-numeric: tabular-nums;
}

.chart-detail strong {
  white-space: nowrap;
}

.chart-detail.hint {
  background: transparent;
  padding-left: 0;
  color: var(--muted);
}

.bar-chart {
  position: relative;
  padding-top: 2px;
}

.bar-y-max {
  font-size: 10px;
  color: var(--muted);
  margin-bottom: 4px;
  font-variant-numeric: tabular-nums;
}

.bars-row {
  display: flex;
  align-items: stretch;
  gap: 2px;
  height: 132px;
  border-bottom: 1px solid var(--line-strong);
  padding: 0 1px;
}

.bar-hit {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  background: transparent;
  padding: 0;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.bar-fill {
  display: block;
  width: 100%;
  max-width: 22px;
  border-radius: 4px 4px 0 0;
  transition: opacity 0.15s ease, filter 0.15s ease;
  min-height: 2px;
}

.kcal-bar {
  background: #d9822b;
}

.cost-bar {
  background: #9a6432;
}

.bar-fill.active {
  filter: brightness(0.82);
  outline: 2px solid #fff8ec;
  outline-offset: -2px;
}

.bars-labels {
  display: flex;
  gap: 2px;
  padding: 6px 1px 0;
  font-size: 9.5px;
  color: var(--muted);
  font-variant-numeric: tabular-nums;
}

.bars-labels span {
  flex: 1;
  min-width: 0;
  text-align: center;
  white-space: nowrap;
  overflow: visible;
}

.chart-empty {
  padding: 34px 10px;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
}

.meal-breakdown {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.breakdown-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 4px 8px;
  align-items: center;
}

.breakdown-top {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.breakdown-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
}

.meal-emoji {
  font-style: normal;
  font-size: 15px;
}

.breakdown-value {
  font-size: 12px;
  color: var(--ink-soft);
  font-weight: 650;
  font-variant-numeric: tabular-nums;
}

.breakdown-bar-track {
  height: 8px;
  border-radius: 999px;
  background: #f5e9d7;
  overflow: hidden;
}

.breakdown-bar {
  height: 100%;
  border-radius: 999px;
  background: #d9822b;
  transition: width 0.3s ease;
}

.breakdown-count {
  font-size: 11px;
  color: var(--muted);
  font-variant-numeric: tabular-nums;
}

.table-card {
  padding: 0 14px;
  border-radius: 18px;
  box-shadow: none;
  margin-bottom: 12px;
}

.table-card summary {
  padding: 13px 0;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-soft);
  cursor: pointer;
}

.table-card table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  margin-bottom: 10px;
  font-variant-numeric: tabular-nums;
}

.table-card th,
.table-card td {
  padding: 6px 4px;
  text-align: left;
  border-top: 1px solid var(--line);
}

.table-card th {
  color: var(--muted);
  font-weight: 650;
  border-top: 0;
}
</style>
