<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>祈愿配置</h1>
        <p>设置商城祈愿活动状态与单次消耗；中奖概率由商品权重实时计算。</p>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>

    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />

    <div class="config-grid">
      <section class="panel config-panel" v-loading="loading">
        <div class="panel-head">
          <div>
            <h3>活动设置</h3>
            <p>保存后立即影响商城下一次祈愿。</p>
          </div>
          <span class="tag-soft" :class="form.enabled ? 'tag-success' : 'tag-muted'">
            {{ form.enabled ? '已开启' : '已关闭' }}
          </span>
        </div>

        <el-form label-position="top" class="config-form">
          <el-form-item label="开启小蜜蜂祈愿">
            <div class="switch-row">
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
            <div class="cost-row">
              <el-input-number v-model="form.drawCost" :min="1" :max="1000000" />
              <span>只小蜜蜂 / 次</span>
            </div>
            <p class="field-hint">实际扣费以用户发起祈愿时的配置为准，并记录在订单中。</p>
          </el-form-item>
        </el-form>

        <div class="panel-actions">
          <span v-if="config.updatedAt" class="updated-text">
            最近更新 {{ formatTime(config.updatedAt) }}
          </span>
          <el-button type="primary" :loading="saving" :disabled="loading" @click="save">
            保存配置
          </el-button>
        </div>
      </section>

      <aside class="panel pool-panel">
        <div class="pool-orbit" aria-hidden="true">
          <span>✦</span>
        </div>
        <p class="pool-label">当前有效奖池</p>
        <p class="pool-value">{{ config.poolCount }}<small>件商品</small></p>
        <p class="pool-desc">
          仅统计已上架、有库存且中奖权重大于 0 的商品。商品上下架、库存或权重变化后会自动更新。
        </p>
        <div class="pool-rule">
          <strong>概率计算</strong>
          <span>商品权重 ÷ 当前全部有效商品权重总和</span>
        </div>
        <el-button type="primary" plain @click="router.push('/goods')">
          前往商品管理设置权重
        </el-button>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchGachaConfig, updateGachaConfig } from '@/api'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const config = reactive({
  enabled: true,
  drawCost: 2,
  poolCount: 0,
  updatedAt: '',
})
const form = reactive({
  enabled: true,
  drawCost: 2,
})

function applyConfig(data) {
  config.enabled = data.enabled !== false
  config.drawCost = Number(data.drawCost) || 2
  config.poolCount = Number(data.poolCount) || 0
  config.updatedAt = data.updatedAt || ''
  form.enabled = config.enabled
  form.drawCost = config.drawCost
}

function formatTime(value) {
  if (!value) return '-'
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
.config-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(280px, 0.65fr);
  gap: 16px;
  align-items: stretch;
}

.config-panel {
  padding: 20px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.panel-head h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 780;
}

.panel-head p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12.5px;
}

.config-form {
  max-width: 560px;
  padding-top: 18px;
}

.switch-row,
.cost-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.switch-row span,
.cost-row span {
  color: var(--muted);
  font-size: 12.5px;
}

.field-hint {
  width: 100%;
  margin: 7px 0 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.panel-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
  padding-top: 18px;
  border-top: 1px solid var(--line);
}

.updated-text {
  margin-right: auto;
  color: var(--muted);
  font-size: 12px;
}

.pool-panel {
  padding: 24px 22px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  background:
    radial-gradient(circle at 88% 12%, rgba(255, 215, 126, 0.22), transparent 34%),
    linear-gradient(150deg, #fffdf7 0%, #f9efdc 100%);
  overflow: hidden;
}

.pool-orbit {
  width: 58px;
  height: 58px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  color: #8b5a14;
  font-size: 27px;
  background: radial-gradient(circle at 35% 30%, #fff9df, #f3ca6a);
  border: 1px solid rgba(177, 97, 23, 0.25);
  box-shadow: 0 0 0 8px rgba(243, 202, 106, 0.16), 0 12px 26px rgba(151, 98, 24, 0.16);
}

.pool-label {
  margin: 22px 0 0;
  color: var(--muted);
  font-size: 12px;
  font-weight: 650;
  letter-spacing: 0.05em;
}

.pool-value {
  margin: 5px 0 0;
  color: var(--ink);
  font-size: 38px;
  line-height: 1;
  font-weight: 850;
  letter-spacing: -0.04em;
}

.pool-value small {
  margin-left: 7px;
  color: var(--muted);
  font-size: 13px;
  font-weight: 650;
  letter-spacing: 0;
}

.pool-desc {
  margin: 13px 0 18px;
  color: var(--ink-soft);
  font-size: 12.5px;
  line-height: 1.65;
}

.pool-rule {
  display: flex;
  flex-direction: column;
  gap: 3px;
  width: 100%;
  margin-bottom: 18px;
  padding: 11px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(217, 130, 43, 0.16);
}

.pool-rule strong {
  font-size: 12px;
}

.pool-rule span {
  color: var(--muted);
  font-size: 11.5px;
}

@media (max-width: 900px) {
  .config-grid {
    grid-template-columns: 1fr;
  }
}
</style>
