<template>
  <article class="meal-card card" :class="{ clickable }" @click="handleClick">
    <div class="meal-thumb" :class="`type-${meal.mealType.toLowerCase()}`">
      <img
        v-if="coverUrl && !imageFailed"
        :src="coverUrl"
        alt="餐食图片"
        loading="lazy"
        @error="imageFailed = true"
      />
      <span v-else>{{ mealIcon }}</span>
      <small v-if="meal.images && meal.images.length > 1">+{{ meal.images.length - 1 }}</small>
    </div>
    <div class="meal-body">
      <div class="meal-head">
        <span class="meal-type">{{ mealLabel(meal.mealType) }}</span>
        <span v-if="meal.isBackfill" class="backfill-tag">补录</span>
        <span class="meal-time">{{ formatTime(meal.mealTime) }}</span>
      </div>
      <p class="meal-items">{{ itemsText }}</p>
      <div class="meal-meta">
        <span class="kcal">🔥 {{ meal.totalCalorie }} 千卡</span>
        <span class="cost">{{ yuan(meal.totalCost) }}</span>
      </div>
    </div>
    <van-icon v-if="clickable" name="arrow" class="meal-arrow" />
  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import { MEAL_TYPE_MAP, formatTime, mealLabel, yuan } from '@/utils'

const props = defineProps({
  meal: { type: Object, required: true },
  clickable: { type: Boolean, default: true },
})

const emit = defineEmits(['click'])

const imageFailed = ref(false)

const coverUrl = computed(() => props.meal.images?.[0]?.url || '')
const mealIcon = computed(() => MEAL_TYPE_MAP[props.meal.mealType]?.icon || '🍽️')
const itemsText = computed(() => {
  const items = props.meal.items || []
  if (!items.length) return props.meal.remark || '暂无菜品明细'
  const names = items.slice(0, 3).map((item) => item.name)
  const suffix = items.length > 3 ? ` 等 ${items.length} 道` : ''
  return names.join('、') + suffix
})

function handleClick() {
  if (props.clickable) emit('click', props.meal)
}
</script>

<style scoped>
.meal-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 18px;
}

.meal-card.clickable {
  cursor: pointer;
  transition: transform 0.15s ease;
}

.meal-card + .meal-card {
  margin-top: 10px;
}

.meal-card.clickable:active {
  transform: scale(0.99);
}

.meal-thumb {
  position: relative;
  width: 64px;
  height: 64px;
  flex-shrink: 0;
  border-radius: 15px;
  display: grid;
  place-items: center;
  font-size: 28px;
  overflow: hidden;
  background: var(--surface-soft);
}

.meal-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.meal-thumb small {
  position: absolute;
  right: 4px;
  bottom: 4px;
  padding: 1px 5px;
  border-radius: 999px;
  background: rgba(43, 33, 24, 0.72);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
}

.type-breakfast { background: #fff0c9; }
.type-lunch { background: #ffe2c4; }
.type-dinner { background: #f6e3d2; }
.type-snack { background: #f9d9d2; }

.meal-body {
  flex: 1;
  min-width: 0;
}

.meal-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.meal-type {
  font-size: 14px;
  font-weight: 750;
}

.backfill-tag {
  padding: 2px 6px;
  border-radius: 999px;
  background: #f7eadf;
  color: #9b6a42;
  font-size: 10px;
  font-weight: 700;
}

.meal-time {
  font-size: 12px;
  color: var(--muted);
}

.meal-items {
  margin: 3px 0 6px;
  color: var(--ink-soft);
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meal-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  font-weight: 650;
}

.kcal {
  color: var(--amber-dark);
}

.cost {
  color: var(--muted);
}

.meal-arrow {
  color: #c9b69f;
  font-size: 14px;
  flex-shrink: 0;
}
</style>
