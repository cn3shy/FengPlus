<template>
  <div class="gacha-settings">
    <div class="section-heading">
      <div>
        <h2>祈愿活动</h2>
        <p>设置商城祈愿活动状态与单次消耗。中奖概率继续由商品管理中的权重和实时库存计算。</p>
      </div>
      <span class="tag-soft" :class="form.enabled ? 'tag-success' : 'tag-muted'">
        {{ form.enabled ? '已开启' : '已关闭' }}
      </span>
    </div>

    <el-alert
      v-if="errorMessage"
      :title="errorMessage"
      type="error"
      show-icon
      :closable="false"
    />

    <el-form v-loading="loading" label-position="top" class="config-form">
      <el-form-item label="开启小蜜蜂祈愿">
        <div class="field-row">
          <el-switch
            v-model="form.enabled"
            active-text="开启"
            inactive-text="关闭"
            inline-prompt
          />
          <span>关闭后商城仍展示入口，但用户无法发起祈愿。</span>
        </div>
      </el-form-item>

      <el-form-item label="单次祈愿消耗">
        <div class="field-row">
          <el-input-number v-model="form.drawCost" :min="1" :max="1000000" />
          <span>只小蜜蜂 / 次</span>
        </div>
        <p class="field-hint">实际扣费以用户发起祈愿时的配置为准，并记录在订单中。</p>
      </el-form-item>

      <div class="panel-actions">
        <span v-if="config.updatedAt">最近更新：{{ formatTime(config.updatedAt) }}</span>
        <el-button type="primary" :loading="saving" :disabled="loading" @click="save">
          保存祈愿配置
        </el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchGachaConfig, updateGachaConfig } from '@/api'

const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const config = reactive({
  enabled: true,
  drawCost: 2,
  updatedAt: '',
})
const form = reactive({
  enabled: true,
  drawCost: 2,
})

function applyConfig(data) {
  config.enabled = data.enabled !== false
  config.drawCost = Number(data.drawCost) || 2
  config.updatedAt = data.updatedAt || ''
  form.enabled = config.enabled
  form.drawCost = config.drawCost
}

function formatTime(value) {
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    applyConfig((await fetchGachaConfig()) || {})
  } catch (error) {
    errorMessage.value = error.message || '加载祈愿配置失败'
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!Number.isInteger(form.drawCost) || form.drawCost < 1) {
    ElMessage.warning('单次祈愿消耗必须是大于 0 的整数')
    return
  }
  saving.value = true
  try {
    const data = await updateGachaConfig({
      enabled: form.enabled,
      drawCost: form.drawCost,
    })
    applyConfig(data || {})
    ElMessage.success('祈愿配置已保存')
  } catch (error) {
    ElMessage.error(error.message || '保存祈愿配置失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.gacha-settings {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.section-heading h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 780;
}

.section-heading p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12.5px;
  line-height: 1.6;
}

.config-form {
  max-width: 720px;
}

.field-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.field-row span,
.field-hint {
  color: var(--muted);
  font-size: 12.5px;
}

.field-hint {
  width: 100%;
  margin: 5px 0 0;
  line-height: 1.55;
}

.panel-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
  margin-top: 8px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.panel-actions span {
  color: var(--muted);
  font-size: 12.5px;
}
</style>
