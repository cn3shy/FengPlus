<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>任务管理</h1>
        <p>自定义任务规则，用户完成后自动发放小蜜蜂。修改或删除任务不影响已发放的小蜜蜂。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新建任务
      </el-button>
    </div>

    <section class="panel">
      <div class="table-wrap">
        <el-table v-loading="loading" :data="items" empty-text="还没有任务，点击右上角新建">
          <el-table-column prop="id" label="ID" width="64" />
          <el-table-column prop="name" label="任务名称" min-width="150" />
          <el-table-column label="触发类型" width="140">
            <template #default="{ row }">
              <span class="tag-soft">{{ triggerLabel(row.triggerType) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="餐次规则" min-width="190">
            <template #default="{ row }">
              <template v-if="row.triggerType === 'MEAL_COMBO' || row.triggerType === 'DAILY_PLAN'">
                <div>{{ comboSummary(row.mealRules) }}</div>
                <div v-if="row.triggerType === 'DAILY_PLAN'" class="budget-summary">
                  {{ budgetSummary(row.ruleConfig) }}
                </div>
              </template>
              <template v-else>
                {{ row.mealType ? mealLabel(row.mealType) : '不限' }}
              </template>
            </template>
          </el-table-column>
          <el-table-column label="结算方式" width="120">
            <template #default="{ row }">
              <span class="tag-soft">{{ settlementLabel(row.settlementMode) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="补录" width="90">
            <template #default="{ row }">
              {{ row.allowBackfill ? '计入' : '不计入' }}
            </template>
          </el-table-column>
          <el-table-column label="目标数值" width="96">
            <template #default="{ row }">
              {{ row.triggerType === 'STREAK_DAYS' ? `${row.targetValue} 天` : '-' }}
            </template>
          </el-table-column>
          <el-table-column label="奖励" width="100">
            <template #default="{ row }">
              <strong class="reward-num">🐝 +{{ row.reward }}</strong>
            </template>
          </el-table-column>
          <el-table-column label="重复方式" width="140">
            <template #default="{ row }">{{ repeatLabel(row.repeatType) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <span class="tag-soft" :class="row.status === 'ACTIVE' ? 'tag-success' : 'tag-muted'">
                {{ row.status === 'ACTIVE' ? '已启用' : '已停用' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="sortNo" label="排序" width="72" align="center" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑任务' : '新建任务'" width="620px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="112px">
        <el-form-item label="任务名称" prop="name">
          <el-input v-model="form.name" maxlength="64" show-word-limit placeholder="例如：记录早餐" />
        </el-form-item>
        <el-form-item label="触发类型" prop="triggerType">
          <el-select v-model="form.triggerType" style="width: 100%" @change="onTriggerChange">
            <el-option label="记录一餐" value="RECORD_MEAL" />
            <el-option label="三餐齐全" value="THREE_MEALS" />
            <el-option label="餐次组合（必选/可选/不可选）" value="MEAL_COMBO" />
            <el-option label="每日预算计划（餐次+金额）" value="DAILY_PLAN" />
            <el-option label="连续记录若干天" value="STREAK_DAYS" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.triggerType === 'RECORD_MEAL'" label="用餐类型">
          <el-select v-model="form.mealType" clearable placeholder="不限" style="width: 100%">
            <el-option label="早餐" value="BREAKFAST" />
            <el-option label="午餐" value="LUNCH" />
            <el-option label="晚餐" value="DINNER" />
            <el-option label="加餐" value="SNACK" />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="form.triggerType === 'MEAL_COMBO' || form.triggerType === 'DAILY_PLAN'"
          label="餐次规则"
          prop="mealRules"
        >
          <div class="meal-rule-list">
            <div v-for="meal in mealOptions" :key="meal.value" class="meal-rule-row">
              <span class="meal-rule-name">{{ meal.label }}</span>
              <el-radio-group v-model="form.mealRules[meal.value]">
                <el-radio-button value="REQUIRED">必选</el-radio-button>
                <el-radio-button value="OPTIONAL">可选</el-radio-button>
                <el-radio-button value="FORBIDDEN">不可选</el-radio-button>
              </el-radio-group>
            </div>
            <p class="form-tip">
              必选餐次必须记录；可选餐次记录与否都行；记录不可选餐次时当天不完成任务。
            </p>
          </div>
        </el-form-item>
        <el-form-item v-if="form.triggerType === 'DAILY_PLAN'" label="每日预算" prop="ruleConfig">
          <div class="budget-rule-list">
            <div class="budget-rule-row">
              <span>每日定额</span>
              <el-input-number
                v-model="form.ruleConfig.dailyLimit"
                :min="0.01"
                :max="99999999.99"
                :precision="2"
                :step="1"
                controls-position="right"
              />
              <span class="unit">元</span>
            </div>
            <div class="budget-rule-row">
              <span>当日消费后剩余金额</span>
              <el-select v-model="form.ruleConfig.remainingOperator" style="width: 118px">
                <el-option label="至少剩余" value="GTE" />
                <el-option label="正好剩余" value="EQ" />
                <el-option label="至多剩余" value="LTE" />
              </el-select>
              <el-input-number
                v-model="form.ruleConfig.remainingAmount"
                :min="0"
                :max="99999999.99"
                :precision="2"
                :step="1"
                controls-position="right"
              />
              <span class="unit">元</span>
            </div>
            <p class="form-tip">
              当日消费为所有已上传餐次金额之和；餐次条件和剩余金额条件需同时满足。
            </p>
          </div>
        </el-form-item>
        <el-form-item v-if="form.triggerType === 'STREAK_DAYS'" label="目标天数" prop="targetValue">
          <el-input-number v-model="form.targetValue" :min="1" :max="3650" />
          <span class="form-hint">连续记录达到该天数后完成</span>
        </el-form-item>
        <el-form-item label="奖励数量" prop="reward">
          <el-input-number v-model="form.reward" :min="1" :max="100000" />
          <span class="form-hint">小蜜蜂数量</span>
        </el-form-item>
        <el-form-item label="结算方式" prop="settlementMode">
          <el-select v-model="form.settlementMode" style="width: 100%">
            <el-option label="提交制（满足后立即完成）" value="ON_SUBMIT" />
            <el-option
              label="每日结算制（次日统一结算）"
              value="DAILY_SETTLEMENT"
              :disabled="form.triggerType === 'STREAK_DAYS'"
            />
          </el-select>
          <p v-if="form.settlementMode === 'DAILY_SETTLEMENT'" class="form-tip">
            当天只记录数据，次日零点后统一判定并发奖；历史餐次修改会重新核算。
          </p>
          <p v-else-if="isComplexTask" class="form-tip warning-tip">
            提交制会在当前记录满足时立即完成，后续记录不可选餐次或超出预算可能收回奖励。
          </p>
        </el-form-item>
        <el-form-item label="补录记录">
          <el-switch v-model="form.allowBackfill" active-text="计入任务" inactive-text="不计入" />
          <p class="form-tip">
            关闭后仍可补录餐食用于记账，但补录记录不会触发任务完成或发放奖励。
          </p>
        </el-form-item>
        <el-form-item label="重复方式" prop="repeatType">
          <el-select v-model="form.repeatType" style="width: 100%">
            <el-option
              v-for="option in repeatOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
              :disabled="form.triggerType === 'DAILY_PLAN' && !dailyPlanRepeatTypes.includes(option.value)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用">
          <el-radio-group v-model="form.status">
            <el-radio value="ACTIVE">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="显示顺序">
          <el-input-number v-model="form.sortNo" :min="0" :max="9999" />
          <span class="form-hint">数字越小越靠前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createTask, deleteTask, fetchTasks, updateTask } from '@/api'

const loading = ref(false)
const saving = ref(false)
const items = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const mealOptions = [
  { label: '早餐', value: 'BREAKFAST' },
  { label: '午餐', value: 'LUNCH' },
  { label: '晚餐', value: 'DINNER' },
  { label: '加餐', value: 'SNACK' },
]

const dailyPlanRepeatTypes = ['DAILY_ONCE', 'ONCE']

const repeatOptions = [
  { label: '每天可重复', value: 'DAILY_REPEAT' },
  { label: '每天一次', value: 'DAILY_ONCE' },
  { label: '只可完成一次', value: 'ONCE' },
  { label: '达到条件后可重复', value: 'REPEATABLE' },
]

function defaultMealRules() {
  return {
    BREAKFAST: 'FORBIDDEN',
    LUNCH: 'REQUIRED',
    DINNER: 'FORBIDDEN',
    SNACK: 'FORBIDDEN',
  }
}

const form = reactive({
  name: '',
  triggerType: 'RECORD_MEAL',
  mealType: '',
  mealRules: defaultMealRules(),
  ruleConfig: {
    dailyLimit: 40,
    remainingOperator: 'GTE',
    remainingAmount: 10,
  },
  settlementMode: 'ON_SUBMIT',
  allowBackfill: true,
  targetValue: 7,
  reward: 1,
  repeatType: 'DAILY_REPEAT',
  status: 'ACTIVE',
  sortNo: 0,
})

const isComplexTask = computed(() =>
  form.triggerType === 'MEAL_COMBO' || form.triggerType === 'DAILY_PLAN',
)

const rules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  triggerType: [{ required: true, message: '请选择触发类型', trigger: 'change' }],
  reward: [{ required: true, message: '请输入奖励数量', trigger: 'blur' }],
  repeatType: [{ required: true, message: '请选择重复方式', trigger: 'change' }],
  settlementMode: [{ required: true, message: '请选择结算方式', trigger: 'change' }],
  mealRules: [
    {
      validator: (_rule, _value, callback) => {
        if (isComplexTask.value && !Object.values(form.mealRules).includes('REQUIRED')) {
          callback(new Error('至少设置一个必选餐次'))
        } else {
          callback()
        }
      },
      trigger: 'change',
    },
  ],
  ruleConfig: [
    {
      validator: (_rule, _value, callback) => {
        if (form.triggerType !== 'DAILY_PLAN') {
          callback()
          return
        }
        if (!form.ruleConfig.dailyLimit || form.ruleConfig.dailyLimit <= 0) {
          callback(new Error('每日预算必须大于 0'))
          return
        }
        if (form.ruleConfig.remainingAmount === null || form.ruleConfig.remainingAmount < 0) {
          callback(new Error('剩余金额不能小于 0'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
  targetValue: [
    {
      validator: (_rule, value, callback) => {
        if (form.triggerType === 'STREAK_DAYS' && (!value || value < 1)) {
          callback(new Error('目标天数必须大于 0'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

const triggerLabels = {
  RECORD_MEAL: '记录一餐',
  THREE_MEALS: '三餐齐全',
  MEAL_COMBO: '餐次组合',
  DAILY_PLAN: '每日预算计划',
  STREAK_DAYS: '连续记录',
}

const repeatLabels = Object.fromEntries(repeatOptions.map((item) => [item.value, item.label]))

const settlementLabels = {
  ON_SUBMIT: '提交制',
  DAILY_SETTLEMENT: '每日结算',
}

const mealLabels = {
  BREAKFAST: '早餐',
  LUNCH: '午餐',
  DINNER: '晚餐',
  SNACK: '加餐',
}

function triggerLabel(value) {
  return triggerLabels[value] || value
}

function repeatLabel(value) {
  return repeatLabels[value] || value || '-'
}

function settlementLabel(value) {
  return settlementLabels[value || 'ON_SUBMIT'] || value
}

function mealLabel(value) {
  return mealLabels[value] || value
}

function comboSummary(ruleMap) {
  if (!ruleMap) return '-'
  const groups = { REQUIRED: [], OPTIONAL: [], FORBIDDEN: [] }
  for (const meal of mealOptions) {
    const rule = ruleMap[meal.value] || 'FORBIDDEN'
    ;(groups[rule] || groups.FORBIDDEN).push(meal.label)
  }
  const parts = []
  if (groups.REQUIRED.length) parts.push(`必选：${groups.REQUIRED.join('、')}`)
  if (groups.OPTIONAL.length) parts.push(`可选：${groups.OPTIONAL.join('、')}`)
  if (groups.FORBIDDEN.length) parts.push(`不可选：${groups.FORBIDDEN.join('、')}`)
  return parts.join('；')
}

function budgetSummary(config) {
  const budget = Number(config?.dailyLimit)
  const amount = Number(config?.remainingAmount)
  if (!Number.isFinite(budget) || !Number.isFinite(amount)) return ''
  const operator = {
    GTE: '至少',
    EQ: '正好',
    LTE: '至多',
  }[config.remainingOperator] || ''
  return `预算 ${budget.toFixed(2)} 元，剩余${operator} ${amount.toFixed(2)} 元`
}

async function load() {
  loading.value = true
  try {
    items.value = (await fetchTasks()) || []
  } catch (error) {
    ElMessage.error(error.message || '加载任务列表失败')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.name = ''
  form.triggerType = 'RECORD_MEAL'
  form.mealType = ''
  Object.assign(form.mealRules, defaultMealRules())
  Object.assign(form.ruleConfig, {
    dailyLimit: 40,
    remainingOperator: 'GTE',
    remainingAmount: 10,
  })
  form.settlementMode = 'ON_SUBMIT'
  form.allowBackfill = true
  form.targetValue = 7
  form.reward = 1
  form.repeatType = 'DAILY_REPEAT'
  form.status = 'ACTIVE'
  form.sortNo = 0
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  form.triggerType = row.triggerType
  form.mealType = row.mealType || ''
  Object.assign(form.mealRules, defaultMealRules(), row.mealRules || {})
  Object.assign(form.ruleConfig, {
    dailyLimit: 40,
    remainingOperator: 'GTE',
    remainingAmount: 10,
    ...(row.ruleConfig || {}),
  })
  form.settlementMode = row.settlementMode || (row.triggerType === 'DAILY_PLAN' ? 'DAILY_SETTLEMENT' : 'ON_SUBMIT')
  form.allowBackfill = row.allowBackfill !== false
  form.targetValue = row.targetValue || 7
  form.reward = row.reward
  form.repeatType = row.repeatType
  form.status = row.status
  form.sortNo = row.sortNo || 0
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  const payload = {
    name: form.name.trim(),
    triggerType: form.triggerType,
    mealType: form.triggerType === 'RECORD_MEAL' ? (form.mealType || '') : '',
    mealRules: isComplexTask.value ? { ...form.mealRules } : {},
    ruleConfig: form.triggerType === 'DAILY_PLAN'
      ? {
          dailyLimit: Number(form.ruleConfig.dailyLimit),
          remainingOperator: form.ruleConfig.remainingOperator,
          remainingAmount: Number(form.ruleConfig.remainingAmount),
        }
      : {},
    settlementMode: form.settlementMode,
    allowBackfill: form.allowBackfill,
    targetValue: form.triggerType === 'STREAK_DAYS' ? form.targetValue : 0,
    reward: form.reward,
    repeatType: form.repeatType,
    status: form.status,
    sortNo: form.sortNo,
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateTask(editingId.value, payload)
      ElMessage.success('任务已更新')
    } else {
      await createTask(payload)
      ElMessage.success('任务已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.message || '保存任务失败')
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除任务「${row.name}」吗？删除后不影响已经发放的小蜜蜂。`,
      '删除任务',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteTask(row.id)
    ElMessage.success('任务已删除')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '删除任务失败')
  }
}

function onTriggerChange(type) {
  if (type === 'DAILY_PLAN') {
    form.settlementMode = 'DAILY_SETTLEMENT'
    if (!dailyPlanRepeatTypes.includes(form.repeatType)) {
      form.repeatType = 'DAILY_ONCE'
    }
  }
  if (type === 'STREAK_DAYS' && form.settlementMode === 'DAILY_SETTLEMENT') {
    form.settlementMode = 'ON_SUBMIT'
  }
}

onMounted(load)
</script>

<style scoped>
.reward-num {
  color: var(--amber-dark);
  font-weight: 750;
  font-variant-numeric: tabular-nums;
}

.form-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--muted);
}

.meal-rule-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.meal-rule-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.meal-rule-name {
  font-size: 13px;
  font-weight: 650;
  color: var(--text, #3c2a12);
}

.form-tip {
  margin: 2px 0 0;
  font-size: 12px;
  line-height: 1.55;
  color: var(--muted);
}

.warning-tip {
  color: #a85c16;
}

.budget-summary {
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
}

.budget-rule-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.budget-rule-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 13px;
}

.budget-rule-row .unit {
  color: var(--muted);
}
</style>
