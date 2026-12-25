<template>
  <div class="page-subpage meal-edit-page">
    <PageNav :title="pageTitle">
      <template #right>
        <button v-if="isEdit" type="button" class="nav-delete" @click="confirmDelete">删除</button>
      </template>
    </PageNav>

    <div class="page edit-content">
      <section class="card form-card meal-type-card">
        <div class="auto-type-row">
          <div>
            <span class="auto-type-label">自动餐次</span>
            <strong class="auto-type-value">
              <span>{{ mealTypeMeta.icon }}</span>{{ mealTypeMeta.label }}
            </strong>
          </div>
          <span class="auto-type-note">按用餐时间自动判定</span>
        </div>
        <p v-if="willBackfill" class="backfill-hint">
          这是补录记录，不计入连续记录或默认任务奖励。
        </p>
        <div class="datetime-row">
          <label class="field-inline">
            <span>日期</span>
            <input v-model="form.mealDate" type="date" :max="today" @change="onDateChange" />
          </label>
          <label class="field-inline">
            <span>时间</span>
            <input v-model="form.mealTime" type="time" @change="syncMealType" />
          </label>
        </div>
      </section>

      <section class="card form-card">
        <div class="card-label-row">
          <h2>餐食图片</h2>
          <span class="muted">最多 4 张</span>
        </div>
        <div class="image-grid">
          <div v-for="(image, index) in form.images" :key="image.fileId" class="image-item">
            <img :src="image.url" alt="餐食图片" />
            <button type="button" class="image-remove" aria-label="移除图片" @click="removeImage(index)">
              <van-icon name="cross" />
            </button>
          </div>
          <button
            v-if="form.images.length < 4"
            type="button"
            class="image-add"
            :disabled="uploading"
            @click="pickFiles"
          >
            <van-loading v-if="uploading" size="20" color="#d9822b" />
            <template v-else>
              <van-icon name="photograph" />
              <span>添加图片</span>
            </template>
          </button>
        </div>
        <input
          ref="fileInput"
          class="hidden-input"
          type="file"
          accept="image/jpeg,image/png,image/webp,image/gif"
          multiple
          @change="onFilesPicked"
        />
      </section>

      <section class="ai-card">
        <div class="ai-copy">
          <span class="ai-badge">✨ AI 估算</span>
          <h3>拍张照，帮你填好热量与消费</h3>
          <p>上传餐食图片后点击估算，结果可以自己修改再保存</p>
        </div>
        <button class="ai-btn" type="button" :disabled="estimating || !form.images.length" @click="runEstimate">
          <van-loading v-if="estimating" size="16" color="#fffaf0" />
          <span>{{ estimating ? '正在识别...' : '开始估算' }}</span>
        </button>
      </section>

      <section class="card form-card">
        <div class="card-label-row">
          <h2>菜品明细</h2>
          <span class="pill">合计 {{ totalCalorie }} 千卡 · {{ yuan(totalCost) }}</span>
        </div>

        <div v-if="!form.items.length" class="empty-block items-empty">
          <span class="empty-icon">🥗</span>
          <strong>还没有菜品</strong>
          <span>可以先用 AI 估算，或手动添加</span>
        </div>

        <div v-for="(item, index) in form.items" :key="index" class="item-card">
          <div class="item-head">
            <span class="item-index">{{ index + 1 }}</span>
            <input
              v-model="item.name"
              class="item-name"
              type="text"
              maxlength="64"
              placeholder="菜品名称，例如：番茄炒蛋"
            />
            <button type="button" class="item-remove" aria-label="删除菜品" @click="removeItem(index)">
              <van-icon name="delete-o" />
            </button>
          </div>
          <div class="item-fields">
            <label>
              <span>分量</span>
              <input v-model="item.portion" type="text" maxlength="64" placeholder="1 份" />
            </label>
            <label>
              <span>热量 (千卡)</span>
              <input v-model="item.calorie" type="number" inputmode="numeric" min="0" />
            </label>
            <label>
              <span>价格 (元)</span>
              <input v-model="item.price" type="number" inputmode="decimal" min="0" step="0.01" />
            </label>
          </div>
        </div>

        <button class="add-item-btn" type="button" @click="addItem">
          <van-icon name="plus" /> 添加一道菜
        </button>
      </section>

      <section class="card form-card">
        <div class="card-label-row">
          <h2>备注</h2>
          <span class="muted">选填</span>
        </div>
        <textarea
          v-model="form.remark"
          class="remark-input"
          maxlength="255"
          rows="2"
          placeholder="今天这顿饭有什么想记下的？"
        ></textarea>
      </section>
    </div>

    <div class="bottom-action">
      <div class="totals">
        <strong>{{ totalCalorie }} <small>千卡</small></strong>
        <span>{{ yuan(totalCost) }}</span>
      </div>
      <button class="btn-primary save-btn" type="button" :disabled="saving || uploading" @click="save">
        {{ saving ? '保存中...' : '保存记录' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import {
  createMeal,
  deleteMeal,
  estimateMeal,
  fetchDayMeals,
  updateMeal,
  uploadImage,
} from '@/api'
import {
  MEAL_TYPE_MAP,
  formatMoney,
  formatTime,
  mealLabel,
  pad2,
  resolveMealType,
  todayString,
  yuan,
} from '@/utils'

const route = useRoute()
const router = useRouter()
const today = todayString()
const isEdit = computed(() => Boolean(route.params.id))
const fileInput = ref(null)
const uploading = ref(false)
const estimating = ref(false)
const saving = ref(false)
const originalMealType = ref('')
const originalMealTime = ref('')

const form = reactive({
  mealType: 'BREAKFAST',
  mealDate: today,
  mealTime: '',
  isBackfill: false,
  remark: '',
  items: [],
  images: [],
})

const mealTypeMeta = computed(() => MEAL_TYPE_MAP[form.mealType] || MEAL_TYPE_MAP.DINNER)
const willBackfill = computed(() => form.isBackfill || form.mealDate < today)

const pageTitle = computed(() => {
  if (isEdit.value) return `编辑${mealLabel(form.mealType)}`
  return `记录${mealLabel(form.mealType)}`
})

const totalCalorie = computed(() =>
  Math.max(0, Math.round(form.items.reduce((sum, item) => sum + (Number(item.calorie) || 0), 0))),
)

const totalCost = computed(() =>
  Math.max(
    0,
    form.items.reduce((sum, item) => sum + (Number(item.price) || 0), 0),
  ).toFixed(2),
)

function nowTime() {
  const now = new Date()
  return `${pad2(now.getHours())}:${pad2(now.getMinutes())}`
}

function emptyItem() {
  return { name: '', portion: '1份', calorie: 0, price: 0 }
}

function initForm() {
  const queryDate = typeof route.query.date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(route.query.date)
    ? route.query.date
    : today
  form.mealDate = queryDate
  form.mealTime = queryDate === today ? nowTime() : '12:00'
  form.mealType = resolveMealType(form.mealTime)
  form.isBackfill = queryDate < today
  form.items = [emptyItem()]
  form.remark = ''
  form.images = []
}

async function loadExisting() {
  const id = Number(route.params.id)
  let date = typeof route.query.date === 'string' ? route.query.date : ''
  if (!date) {
    showToast('缺少用餐日期参数')
    router.replace('/profile')
    return
  }
  try {
    const data = await fetchDayMeals(date)
    const meal = (data.meals || []).find((item) => Number(item.id) === id)
    if (!meal) {
      showToast('用餐记录不存在或已删除')
      router.back()
      return
    }
    form.mealDate = meal.mealDate || date
    form.mealType = meal.mealType || resolveMealType(nowTime())
    form.mealTime = formatTime(meal.mealTime) || nowTime()
    form.isBackfill = Boolean(meal.isBackfill)
    originalMealType.value = form.mealType
    originalMealTime.value = form.mealTime
    form.remark = meal.remark || ''
    form.items = (meal.items || []).map((item) => ({
      name: item.name || '',
      portion: item.portion || '1份',
      calorie: Number(item.calorie) || 0,
      price: Number(item.price) || 0,
    }))
    if (!form.items.length) form.items = [emptyItem()]
    form.images = (meal.images || []).map((image) => ({
      fileId: image.fileId,
      url: image.url,
    }))
  } catch (error) {
    showToast(error.message || '加载失败')
    router.back()
  }
}

function onDateChange() {
  if (!form.mealDate) form.mealDate = today
}

function syncMealType() {
  if (!form.mealTime) return
  form.mealType = isEdit.value && form.mealTime === originalMealTime.value
    ? originalMealType.value
    : resolveMealType(form.mealTime)
}

function pickFiles() {
  fileInput.value?.click()
}

async function onFilesPicked(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return
  const remaining = 4 - form.images.length
  if (remaining <= 0) {
    showToast('最多上传 4 张图片')
    return
  }
  const selected = files.slice(0, remaining)
  if (files.length > remaining) {
    showToast(`最多还能添加 ${remaining} 张，已为你选择前 ${remaining} 张`)
  }
  uploading.value = true
  try {
    for (const file of selected) {
      if (file.size > 10 * 1024 * 1024) {
        showToast(`「${file.name}」超过 10MB，已跳过`)
        continue
      }
      try {
        const result = await uploadImage(file)
        form.images.push({ fileId: result.id, url: result.url })
      } catch (error) {
        showToast(error.message || '图片上传失败')
      }
    }
  } finally {
    uploading.value = false
  }
}

function removeImage(index) {
  form.images.splice(index, 1)
}

function addItem() {
  form.items.push(emptyItem())
}

function removeItem(index) {
  form.items.splice(index, 1)
}

async function runEstimate() {
  if (!form.images.length) {
    showToast('请先上传餐食图片')
    return
  }
  estimating.value = true
  try {
    const result = await estimateMeal(form.images.map((image) => image.fileId))
    form.items = (result.items || []).map((item) => ({
      name: item.name || '',
      portion: item.portion || '1份',
      calorie: Number(item.calorie) || 0,
      price: Number(item.price) || 0,
    }))
    if (!form.items.length) form.items = [emptyItem()]
    showToast('已根据图片估算，可自行修改后保存')
  } catch (error) {
    showToast(error.message || 'AI 估算失败，请手动填写')
  } finally {
    estimating.value = false
  }
}

function validateForm() {
  if (!form.mealDate) return '请选择用餐日期'
  if (form.mealDate > today) return '不能记录未来日期的用餐'
  if (!form.mealTime) return '请选择用餐时间'
  if (!form.items.length) return '请至少添加一道菜品'
  for (let i = 0; i < form.items.length; i += 1) {
    const item = form.items[i]
    if (!item.name || !String(item.name).trim()) {
      return `请填写第 ${i + 1} 道菜的名称`
    }
    if (Number(item.calorie) < 0 || Number.isNaN(Number(item.calorie))) {
      return `第 ${i + 1} 道菜的热量不正确`
    }
    if (Number(item.price) < 0 || Number.isNaN(Number(item.price))) {
      return `第 ${i + 1} 道菜的价格不正确`
    }
  }
  return ''
}

function navigateBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.replace('/')
  }
}

async function save() {
  const error = validateForm()
  if (error) {
    showToast(error)
    return
  }
  saving.value = true
  const time = form.mealTime || nowTime()
  const normalizedTime = time.length === 5 ? `${time}:00` : time
  const payload = {
    mealDate: form.mealDate,
    mealTime: `${form.mealDate}T${normalizedTime}`,
    remark: form.remark ? form.remark.trim() : '',
    items: form.items.map((item) => ({
      name: String(item.name).trim(),
      portion: String(item.portion || '').trim() || '1份',
      calorie: Math.round(Number(item.calorie) || 0),
      price: Number(formatMoney(item.price)),
    })),
    imageIds: form.images.map((image) => image.fileId),
  }
  try {
    const result = isEdit.value
      ? await updateMeal(route.params.id, payload)
      : await createMeal(payload)
    let message = '保存成功'
    if (result.pointsEarned > 0) {
      message = `保存成功，获得 ${result.pointsEarned} 小蜜蜂`
      if (result.completedTasks && result.completedTasks.length) {
        message += ` · ${result.completedTasks.join('、')}`
      }
    } else if (result.revokedPoints > 0) {
      message = `保存成功，收回 ${result.revokedPoints} 小蜜蜂`
      if (result.revokedTasks && result.revokedTasks.length) {
        message += ` · ${result.revokedTasks.join('、')}`
      }
    }
    showToast({ message, duration: 2200 })
    navigateBack()
  } catch (error) {
    showToast(error.message || '保存失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

function confirmDelete() {
  showConfirmDialog({
    title: '删除这条记录',
    message: '删除后会重新计算任务，不满足条件的任务奖励将被收回，确定删除吗？',
    confirmButtonText: '删除',
    confirmButtonColor: '#d36a5a',
  })
    .then(async () => {
      try {
        await deleteMeal(route.params.id)
        showToast('已删除')
        navigateBack()
      } catch (error) {
        showToast(error.message || '删除失败')
      }
    })
    .catch(() => {})
}

onMounted(async () => {
  initForm()
  if (isEdit.value) {
    await loadExisting()
  }
})
</script>

<style scoped>
.meal-edit-page {
  padding-bottom: 118px;
}

.nav-delete {
  border: 0;
  background: transparent;
  color: #c46456;
  font-size: 14px;
  font-weight: 650;
  padding: 4px 2px;
}

.edit-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 12px;
}

.form-card {
  padding: 16px;
  border-radius: 20px;
  box-shadow: none;
}

.card-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.card-label-row h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 750;
}

.card-label-row .muted {
  font-size: 12px;
}

.auto-type-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.auto-type-label {
  display: block;
  color: var(--muted);
  font-size: 11.5px;
  font-weight: 650;
}

.auto-type-value {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 3px;
  font-size: 19px;
  color: var(--amber-dark);
}

.auto-type-note {
  color: var(--muted);
  font-size: 12px;
}

.backfill-hint {
  margin: 12px 0 0;
  padding: 9px 11px;
  border-radius: 12px;
  background: #f8eee5;
  color: #8b5c38;
  font-size: 12px;
  line-height: 1.5;
}

.datetime-row {
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: 10px;
  margin-top: 12px;
}

.field-inline {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 9px 12px;
  border-radius: 13px;
  background: var(--surface-soft);
  font-size: 11.5px;
  color: var(--muted);
  font-weight: 650;
}

.field-inline input {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
  width: 100%;
  outline: none;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.image-item,
.image-add {
  position: relative;
  aspect-ratio: 1;
  border-radius: 14px;
  overflow: hidden;
}

.image-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.image-remove {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 22px;
  height: 22px;
  border: 0;
  border-radius: 50%;
  background: rgba(43, 33, 24, 0.7);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 11px;
  padding: 0;
}

.image-add {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border: 1.5px dashed var(--line-strong);
  background: #fffdf8;
  color: var(--muted);
  font-size: 11.5px;
  font-weight: 600;
}

.image-add .van-icon {
  font-size: 22px;
  color: var(--amber-deep);
}

.hidden-input {
  display: none;
}

.ai-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  border-radius: 20px;
  background:
    radial-gradient(circle at 100% 0%, rgba(255, 255, 255, 0.45), transparent 42%),
    linear-gradient(135deg, #ffd56b 0%, #f4b04a 100%);
  color: #3c2a12;
  box-shadow: 0 10px 26px rgba(217, 130, 43, 0.18);
}

.ai-badge {
  display: inline-flex;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.65);
  font-size: 11.5px;
  font-weight: 750;
}

.ai-copy h3 {
  margin: 7px 0 4px;
  font-size: 16px;
  font-weight: 800;
}

.ai-copy p {
  margin: 0;
  font-size: 12.5px;
  color: #6d502d;
  line-height: 1.55;
}

.ai-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 42px;
  border: 0;
  border-radius: 13px;
  background: #3c2a12;
  color: #fff7e8;
  font-size: 14px;
  font-weight: 700;
}

.ai-btn:disabled {
  opacity: 0.5;
}

.items-empty {
  padding: 18px 10px;
}

.item-card {
  padding: 12px;
  border-radius: 15px;
  background: #fffaf2;
  border: 1px solid var(--line);
}

.item-card + .item-card {
  margin-top: 10px;
}

.item-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.item-index {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 11px;
  font-weight: 750;
  flex-shrink: 0;
}

.item-name {
  flex: 1;
  min-width: 0;
  border: 0;
  background: transparent;
  font-size: 15px;
  font-weight: 700;
  outline: none;
  padding: 2px 0;
}

.item-name::placeholder,
.item-fields input::placeholder,
.remark-input::placeholder {
  color: #bdac98;
  font-weight: 500;
}

.item-remove {
  border: 0;
  background: transparent;
  color: #c7a58f;
  font-size: 17px;
  padding: 4px;
}

.item-fields {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}

.item-fields label {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 7px 9px;
  border-radius: 10px;
  background: var(--surface);
  border: 1px solid var(--line);
  font-size: 11px;
  color: var(--muted);
  font-weight: 650;
}

.item-fields input {
  border: 0;
  background: transparent;
  outline: none;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
  width: 100%;
  padding: 0;
}

.add-item-btn {
  width: 100%;
  margin-top: 12px;
  padding: 11px;
  border-radius: 14px;
  border: 1.5px dashed var(--line-strong);
  background: transparent;
  color: var(--amber-dark);
  font-size: 13.5px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.remark-input {
  width: 100%;
  border: 0;
  border-radius: 13px;
  background: var(--surface-soft);
  padding: 10px 12px;
  resize: none;
  outline: none;
  font-size: 14px;
  line-height: 1.6;
}

.bottom-action {
  position: fixed;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  z-index: 40;
  width: 100%;
  max-width: 480px;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom, 0px));
  background: rgba(255, 252, 245, 0.96);
  backdrop-filter: blur(14px);
  border-top: 1px solid var(--line);
}

.totals {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 94px;
}

.totals strong {
  font-size: 20px;
  font-weight: 850;
  letter-spacing: -0.02em;
  color: var(--ink);
}

.totals strong small {
  font-size: 11px;
  font-weight: 650;
  color: var(--muted);
}

.totals span {
  font-size: 12px;
  color: var(--amber-dark);
  font-weight: 700;
}

.save-btn {
  flex: 1;
  min-height: 48px;
  border-radius: 15px;
  font-size: 15.5px;
}
</style>
