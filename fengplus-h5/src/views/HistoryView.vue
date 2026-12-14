<template>
  <div class="page page-with-nav">
    <header class="hero-header">
      <div>
        <p class="hero-eyebrow">每一餐都值得记住</p>
        <h1 class="hero-title">记录历史</h1>
      </div>
      <span class="month-badge">{{ monthLabel }}</span>
    </header>

    <section class="card calendar-card">
      <div class="calendar-head">
        <button type="button" class="month-arrow" aria-label="上个月" @click="changeMonth(-1)">
          <van-icon name="arrow-left" />
        </button>
        <div class="month-title">
          <strong>{{ monthLabel }}</strong>
          <span v-if="monthly" class="month-total">
            本月 {{ monthly.mealCount }} 餐 · {{ monthly.totalCalorie }} 千卡 · {{ yuan(monthly.totalCost) }}
          </span>
          <span v-else class="month-total">本月还没有记录</span>
        </div>
        <button
          type="button"
          class="month-arrow"
          aria-label="下个月"
          :disabled="isCurrentMonth"
          @click="changeMonth(1)"
        >
          <van-icon name="arrow" />
        </button>
      </div>

      <div class="week-row">
        <span v-for="day in weekNames" :key="day">{{ day }}</span>
      </div>
      <div class="days-grid">
        <button
          v-for="(cell, index) in calendarCells"
          :key="index"
          type="button"
          class="day-cell"
          :class="{
            blank: !cell.date,
            selected: cell.date === selectedDate,
            today: cell.date === today,
            future: cell.future,
            hasRecord: cell.mealCount > 0,
          }"
          :disabled="!cell.date || cell.future"
          @click="selectDate(cell)"
        >
          <span class="day-number">{{ cell.day }}</span>
          <i v-if="cell.mealCount > 0" class="day-dot"></i>
        </button>
      </div>
    </section>

    <section class="selected-panel">
      <div class="section-title-row">
        <div>
          <h2 class="section-title">{{ formatDateCN(selectedDate) }}</h2>
          <p class="selected-sub">
            <template v-if="dayData.mealCount">
              {{ dayData.mealCount }} 餐 · {{ dayData.totalCalorie }} 千卡 · {{ yuan(dayData.totalCost) }}
            </template>
            <template v-else>这一天还没有记录</template>
          </p>
        </div>
      </div>

      <div v-if="selectedDate <= today" class="quick-add-row">
        <button
          v-for="type in MEAL_TYPES"
          :key="type.value"
          type="button"
          class="quick-add"
          @click="addMeal(type.value)"
        >
          <span>{{ type.icon }}</span>{{ type.label }}
          <van-icon name="plus" />
        </button>
      </div>

      <div v-if="loadingDay" class="day-loading">正在加载...</div>
      <template v-else>
        <MealCard
          v-for="meal in dayData.meals"
          :key="meal.id"
          :meal="meal"
          @click="editMeal(meal)"
        />
        <div v-if="!dayData.meals.length && selectedDate <= today" class="card empty-block">
          <span class="empty-icon">📅</span>
          <strong>这一天还没有记录</strong>
          <span>点击上方按钮补记一餐吧</span>
        </div>
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import MealCard from '@/components/MealCard.vue'
import { fetchDayMeals, fetchMonthlyStats } from '@/api'
import { MEAL_TYPES, formatDateCN, pad2, todayString, yuan } from '@/utils'

const router = useRouter()
const today = todayString()
const weekNames = ['一', '二', '三', '四', '五', '六', '日']

const selectedDate = ref(today)
const month = ref(today.slice(0, 7))
const monthly = ref(null)
const dayStats = ref({})
const loadingDay = ref(false)
const dayData = reactive({
  date: today,
  totalCalorie: 0,
  totalCost: 0,
  mealCount: 0,
  meals: [],
})

const monthLabel = computed(() => {
  const [year, m] = month.value.split('-')
  return `${year}年${Number(m)}月`
})

const isCurrentMonth = computed(() => month.value >= today.slice(0, 7))

const calendarCells = computed(() => {
  const [year, m] = month.value.split('-').map(Number)
  const firstWeekday = (new Date(year, m - 1, 1).getDay() + 6) % 7
  const daysInMonth = new Date(year, m, 0).getDate()
  const cells = []
  for (let i = 0; i < firstWeekday; i += 1) {
    cells.push({ date: '', day: '', mealCount: 0 })
  }
  for (let d = 1; d <= daysInMonth; d += 1) {
    const date = `${year}-${pad2(m)}-${pad2(d)}`
    cells.push({
      date,
      day: d,
      mealCount: dayStats.value[date]?.mealCount || 0,
      future: date > today,
    })
  }
  return cells
})

async function loadMonth() {
  try {
    const data = await fetchMonthlyStats(month.value)
    monthly.value = data
    const map = {}
    for (const day of data.days || []) {
      if (day.mealCount > 0) map[day.date] = day
    }
    dayStats.value = map
  } catch (error) {
    showToast(error.message || '加载月度记录失败')
  }
}

async function loadDay(date) {
  loadingDay.value = true
  try {
    const data = await fetchDayMeals(date)
    Object.assign(dayData, data)
  } catch (error) {
    showToast(error.message || '加载当天记录失败')
  } finally {
    loadingDay.value = false
  }
}

function changeMonth(delta) {
  const [year, m] = month.value.split('-').map(Number)
  const date = new Date(year, m - 1 + delta, 1)
  const next = `${date.getFullYear()}-${pad2(date.getMonth() + 1)}`
  if (next > today.slice(0, 7)) return
  month.value = next
  const [ny, nm] = next.split('-').map(Number)
  const lastDay = new Date(ny, nm, 0).getDate()
  const candidate = `${next}-${pad2(Math.min(Number(selectedDate.value.slice(8, 10)), lastDay))}`
  selectedDate.value = candidate > today ? today : candidate
  loadMonth()
  loadDay(selectedDate.value)
}

function selectDate(cell) {
  if (!cell.date || cell.future) return
  selectedDate.value = cell.date
  loadDay(cell.date)
}

function addMeal(type) {
  router.push({ name: 'meal-new', query: { type, date: selectedDate.value } })
}

function editMeal(meal) {
  router.push({
    name: 'meal-edit',
    params: { id: meal.id },
    query: { type: meal.mealType, date: selectedDate.value },
  })
}

onMounted(async () => {
  await loadMonth()
  await loadDay(selectedDate.value)
})
</script>

<style scoped>
.month-badge {
  padding: 6px 12px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 12.5px;
  font-weight: 750;
  white-space: nowrap;
}

.calendar-card {
  padding: 14px 12px 12px;
  border-radius: 22px;
}

.calendar-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.month-arrow {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: var(--surface-soft);
  color: var(--ink-soft);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.month-arrow:disabled {
  opacity: 0.35;
}

.month-title {
  flex: 1;
  text-align: center;
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.month-title strong {
  font-size: 15px;
  font-weight: 750;
}

.month-total {
  font-size: 11.5px;
  color: var(--muted);
}

.week-row {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  text-align: center;
  font-size: 11.5px;
  color: var(--muted);
  font-weight: 650;
  margin-bottom: 4px;
}

.days-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
}

.day-cell {
  position: relative;
  aspect-ratio: 1;
  border: 0;
  background: transparent;
  border-radius: 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  font-size: 13.5px;
  font-weight: 650;
  color: var(--ink-soft);
  padding: 0;
}

.day-cell.blank {
  pointer-events: none;
}

.day-cell.today .day-number {
  color: var(--amber-dark);
  font-weight: 800;
}

.day-cell.future {
  color: #cfc0ad;
}

.day-cell.hasRecord {
  background: #fff4e2;
}

.day-cell.selected {
  background: var(--amber-deep);
  color: #fffdf8;
  box-shadow: 0 8px 16px rgba(217, 130, 43, 0.25);
}

.day-cell.selected.today .day-number {
  color: #fffdf8;
}

.day-dot {
  position: absolute;
  bottom: 7px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--amber-deep);
}

.day-cell.selected .day-dot {
  background: #fff3d8;
}

.selected-panel {
  margin-top: 8px;
}

.selected-sub {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--muted);
}

.quick-add-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 12px;
}

.quick-add {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
  padding: 9px 2px;
  border-radius: 13px;
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--ink-soft);
  font-size: 12px;
  font-weight: 650;
}

.quick-add .van-icon {
  color: var(--amber-deep);
  font-size: 12px;
}

.day-loading {
  text-align: center;
  padding: 26px;
  color: var(--muted);
  font-size: 13px;
}
</style>
