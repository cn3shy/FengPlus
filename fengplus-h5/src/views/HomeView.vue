<template>
  <div class="page page-with-nav">
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" success-text="已刷新">
      <header class="hero-header">
        <div>
          <p class="hero-eyebrow">{{ dateText }}</p>
          <h1 class="hero-title">{{ greeting }}，{{ nickname }}</h1>
          <p class="hero-subtitle">今天也要好好吃饭呀</p>
        </div>
        <button class="avatar-btn" type="button" aria-label="我的" @click="router.push('/profile')">
          <img v-if="user?.avatarUrl" :src="user.avatarUrl" alt="头像" />
          <span v-else>{{ initial }}</span>
        </button>
      </header>

      <section class="summary-card">
        <div class="summary-deco deco-1"></div>
        <div class="summary-deco deco-2"></div>
        <div class="summary-top">
          <div>
            <span class="summary-label">今日摄入</span>
            <div class="summary-calorie">
              <strong>{{ day.totalCalorie ?? 0 }}</strong>
              <span>千卡</span>
            </div>
          </div>
          <div class="summary-side">
            <div class="summary-mini">
              <span>今日消费</span>
              <strong>{{ yuan(day.totalCost ?? 0) }}</strong>
            </div>
            <div class="summary-mini">
              <span>连续记录</span>
              <strong>{{ user?.streakDays ?? 0 }} 天</strong>
            </div>
          </div>
        </div>
        <div class="summary-actions">
          <button type="button" @click="router.push('/tasks')">
            <van-icon name="medal-o" /> 任务中心
          </button>
        </div>
      </section>

      <div v-if="loading" class="loading-block">
        <div class="skeleton-line"></div>
        <div class="skeleton-card"></div>
        <div class="skeleton-card"></div>
      </div>

      <template v-else>
        <div v-if="!day.meals.length" class="card empty-day-card">
          <span class="empty-day-icon">🍽️</span>
          <strong>今天还没有用餐记录</strong>
          <span>点击右下角 + 选择餐食开始记录吧</span>
        </div>
        <section v-for="type in visibleMealTypes" :key="type.value" class="meal-section">
          <div class="section-title-row">
            <div class="meal-section-title">
              <span class="meal-emoji">{{ type.icon }}</span>
              <div>
                <h2 class="section-title">{{ type.label }}</h2>
                <p class="meal-hint">{{ type.hint }}</p>
              </div>
            </div>
            <span class="meal-section-total">
              {{ typeTotals(type.value).calorie }} 千卡 · {{ yuan(typeTotals(type.value).cost) }}
            </span>
          </div>

          <MealCard
            v-for="meal in mealsOf(type.value)"
            :key="meal.id"
            :meal="meal"
            @click="editMeal(meal, type.value)"
          />
        </section>
      </template>
    </van-pull-refresh>

    <button class="meal-fab" type="button" aria-label="记录餐食" @click="showTypeSheet = true">
      <van-icon name="plus" />
    </button>
    <van-action-sheet
      v-model:show="showTypeSheet"
      :actions="mealActions"
      cancel-text="取消"
      description="选择要记录的餐食"
      @select="onSelectMealType"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import MealCard from '@/components/MealCard.vue'
import { fetchDayMeals, fetchMe } from '@/api'
import { authState } from '@/auth'
import { MEAL_TYPES, formatDateCN, todayString, yuan } from '@/utils'

const router = useRouter()
const date = todayString()
const loading = ref(true)
const refreshing = ref(false)
const showTypeSheet = ref(false)
const mealActions = MEAL_TYPES.map((type) => ({
  name: `${type.icon} ${type.label}`,
  subname: type.hint,
  value: type.value,
}))
const day = reactive({
  date,
  totalCalorie: 0,
  totalCost: 0,
  mealCount: 0,
  meals: [],
})

const user = computed(() => authState.user)
const nickname = computed(() => user.value?.nickname || '朋友')
const initial = computed(() => (nickname.value || 'F').slice(0, 1).toUpperCase())
const dateText = computed(() => formatDateCN(date))
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

function mealsOf(type) {
  return (day.meals || []).filter((meal) => meal.mealType === type)
}

const visibleMealTypes = computed(() => MEAL_TYPES.filter((type) => mealsOf(type.value).length > 0))

function onSelectMealType(action) {
  showTypeSheet.value = false
  addMeal(action.value)
}

function typeTotals(type) {
  const list = mealsOf(type)
  return list.reduce(
    (acc, meal) => ({
      count: acc.count + 1,
      calorie: acc.calorie + Number(meal.totalCalorie || 0),
      cost: acc.cost + Number(meal.totalCost || 0),
    }),
    { count: 0, calorie: 0, cost: 0 },
  )
}

async function load() {
  try {
    const data = await fetchDayMeals(date)
    Object.assign(day, data)
    if (authState.user) {
      try {
        const me = await fetchMe()
        Object.assign(authState.user, me)
      } catch {
        // 忽略刷新用户信息失败
      }
    }
  } catch (error) {
    showToast(error.message || '加载失败，请稍后重试')
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function onRefresh() {
  load()
}

function addMeal(type) {
  router.push({ name: 'meal-new', query: { type, date } })
}

function editMeal(meal, type) {
  router.push({ name: 'meal-edit', params: { id: meal.id }, query: { type, date } })
}

onMounted(load)
</script>

<style scoped>
.avatar-btn {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  border: 2px solid #fff;
  background: var(--surface-warm);
  box-shadow: 0 6px 16px rgba(96, 63, 22, 0.14);
  overflow: hidden;
  display: grid;
  place-items: center;
  font-weight: 800;
  color: var(--amber-dark);
  flex-shrink: 0;
  padding: 0;
}

.avatar-btn img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.summary-card {
  position: relative;
  overflow: hidden;
  padding: 20px 18px 16px;
  border-radius: 26px;
  color: #fffaf0;
  background: linear-gradient(135deg, #f7b84e 0%, #e58e2c 55%, #cf7520 100%);
  box-shadow: 0 18px 36px rgba(217, 130, 43, 0.28);
}

.summary-deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.14);
  pointer-events: none;
}

.deco-1 {
  width: 150px;
  height: 150px;
  top: -70px;
  right: -40px;
}

.deco-2 {
  width: 90px;
  height: 90px;
  bottom: -45px;
  left: -25px;
  background: rgba(255, 255, 255, 0.1);
}

.summary-top {
  position: relative;
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.summary-label {
  font-size: 12.5px;
  font-weight: 650;
  opacity: 0.9;
  letter-spacing: 0.06em;
}

.summary-calorie {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 4px;
}

.summary-calorie strong {
  font-size: 44px;
  line-height: 1.05;
  letter-spacing: -0.04em;
  font-weight: 850;
}

.summary-calorie span {
  font-size: 13px;
  font-weight: 650;
  opacity: 0.9;
}

.summary-side {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 112px;
}

.summary-mini {
  display: flex;
  flex-direction: column;
  padding: 8px 10px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(4px);
}

.summary-mini span {
  font-size: 11px;
  opacity: 0.85;
}

.summary-mini strong {
  font-size: 14px;
  font-weight: 750;
}

.summary-actions {
  position: relative;
  display: flex;
  gap: 8px;
  margin-top: 16px;
}

.summary-actions button {
  flex: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 8px 4px;
  border: 0;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.2);
  color: #fffdf6;
  font-size: 12px;
  font-weight: 650;
}

.summary-actions button:active {
  background: rgba(255, 255, 255, 0.3);
}

.empty-day-card {
  margin-top: 16px;
  padding: 36px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
  box-shadow: none;
}

.empty-day-icon {
  font-size: 40px;
  line-height: 1;
}

.empty-day-card strong {
  color: var(--ink-soft);
  font-size: 15px;
}

.meal-fab {
  position: fixed;
  right: max(18px, calc((100vw - 480px) / 2 + 18px));
  bottom: calc(82px + env(safe-area-inset-bottom, 0px));
  z-index: 45;
  width: 56px;
  height: 56px;
  border: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #f6b54c, #d9822b);
  color: #fffdf8;
  font-size: 26px;
  box-shadow: 0 14px 28px rgba(217, 130, 43, 0.38);
  transition: transform 0.15s ease;
}

.meal-fab:active {
  transform: scale(0.94);
}

.meal-section {
  margin-top: 12px;
}

.meal-section-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.meal-emoji {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: var(--surface);
  border: 1px solid var(--line);
  font-size: 20px;
}

.meal-hint {
  margin: 0;
  color: var(--muted);
  font-size: 11.5px;
}

.meal-section-total {
  font-size: 12px;
  color: var(--muted);
  font-weight: 650;
  white-space: nowrap;
}

.empty-meal-btn {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 14px;
  border-radius: 18px;
  border: 1.5px dashed var(--line-strong);
  background: rgba(255, 255, 255, 0.55);
  text-align: left;
  color: var(--ink-soft);
}

.empty-meal-btn .empty-plus {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 17px;
  flex-shrink: 0;
}

.empty-meal-btn strong {
  display: block;
  font-size: 14px;
  color: var(--ink);
}

.empty-meal-btn small {
  font-size: 11.5px;
  color: var(--muted);
}

.empty-arrow {
  margin-left: auto;
  color: #c9b69f;
}

.add-more-btn {
  width: 100%;
  margin-top: 10px;
  padding: 10px;
  border-radius: 14px;
  border: 1.5px dashed var(--line-strong);
  background: transparent;
  color: var(--amber-dark);
  font-size: 13px;
  font-weight: 650;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.loading-block {
  padding-top: 16px;
}

.skeleton-line,
.skeleton-card {
  background: linear-gradient(90deg, #f4e7d3 25%, #fbf1e2 50%, #f4e7d3 75%);
  background-size: 200% 100%;
  animation: shimmer 1.3s infinite;
  border-radius: 16px;
}

.skeleton-line {
  height: 24px;
  width: 45%;
  margin-bottom: 14px;
}

.skeleton-card {
  height: 88px;
  margin-bottom: 12px;
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>
