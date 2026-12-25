export const MEAL_TYPES = [
  { value: 'BREAKFAST', label: '早餐', short: '早', icon: '🍳', hint: '开启元气满满的一天' },
  { value: 'LUNCH', label: '午餐', short: '午', icon: '🍱', hint: '好好吃饭，补充能量' },
  { value: 'DINNER', label: '晚餐', short: '晚', icon: '🍲', hint: '温柔收尾今天' },
  { value: 'SNACK', label: '加餐', short: '加', icon: '🍎', hint: '水果、甜点或小零食' },
]

export const MEAL_TYPE_MAP = Object.fromEntries(MEAL_TYPES.map((item) => [item.value, item]))

export function mealLabel(type) {
  return MEAL_TYPE_MAP[type]?.label || '用餐'
}

export function pad2(value) {
  return String(value).padStart(2, '0')
}

export function toDateString(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`
}

export function todayString() {
  return toDateString(new Date())
}

export function parseDateLocal(dateStr) {
  const [y, m, d] = String(dateStr).split('-').map(Number)
  return new Date(y, (m || 1) - 1, d || 1)
}

export function formatDateCN(dateStr) {
  if (!dateStr) return ''
  const date = parseDateLocal(dateStr)
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
  return `${date.getMonth() + 1}月${date.getDate()}日 ${week}`
}

export function formatTime(timeStr) {
  if (!timeStr) return ''
  const text = String(timeStr)
  if (text.includes('T')) return text.slice(11, 16)
  if (text.includes(' ')) return text.slice(11, 16)
  return text.slice(0, 5)
}

export function formatDateTimeShort(value) {
  if (!value) return ''
  const text = String(value).replace('T', ' ')
  return text.slice(0, 16)
}

export function formatMoney(value) {
  const number = Number(value || 0)
  return number.toFixed(2)
}

export function yuan(value) {
  return `¥${formatMoney(value)}`
}

export function resolveMealType(timeValue) {
  let minutes
  if (timeValue instanceof Date) {
    minutes = timeValue.getHours() * 60 + timeValue.getMinutes()
  } else {
    const parts = String(timeValue || '').split(':').map(Number)
    minutes = parts.length >= 2 && Number.isFinite(parts[0]) && Number.isFinite(parts[1])
      ? parts[0] * 60 + parts[1]
      : new Date().getHours() * 60 + new Date().getMinutes()
  }
  if (minutes >= 5 * 60 && minutes < 11 * 60) return 'BREAKFAST'
  if (minutes >= 11 * 60 && minutes < 17 * 60) return 'LUNCH'
  return 'DINNER'
}

export function showToastMessage(message) {
  window.dispatchEvent(new CustomEvent('fp:toast', { detail: message }))
}
