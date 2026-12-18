<template>
  <div :class="embedded ? 'ai-embedded' : 'page-wrap'">
    <div class="page-heading" :class="{ 'embedded-heading': embedded }">
      <div>
        <h1 v-if="!embedded">AI 调用统计</h1>
        <h2 v-else>AI 调用统计</h2>
        <p>查看 DeepSeek 识别餐食图片的调用次数、Token 用量和最近调用记录。</p>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>

    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />

    <div class="stats-grid" v-loading="loading">
      <article class="stat-card">
        <span class="stat-icon" style="background: #fff1d6">✨</span>
        <div>
          <p class="stat-label">总调用次数</p>
          <p class="stat-value">{{ summary.totalCalls }}<small>次</small></p>
          <p class="stat-sub">今日 {{ summary.todayCalls }} 次</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #e9f2e9">✅</span>
        <div>
          <p class="stat-label">成功次数</p>
          <p class="stat-value">{{ summary.successCount }}<small>次</small></p>
          <p class="stat-sub">成功率 {{ successRate }}%</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #fbedeb">⚠️</span>
        <div>
          <p class="stat-label">失败次数</p>
          <p class="stat-value">{{ summary.failCount }}<small>次</small></p>
          <p class="stat-sub">包含网络或格式解析失败</p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon" style="background: #eaf1f7">🔢</span>
        <div>
          <p class="stat-label">总 Token 用量</p>
          <p class="stat-value">{{ formatInt(summary.totalTokens) }}</p>
          <p class="stat-sub">Prompt {{ formatInt(summary.totalPromptTokens) }} · Completion {{ formatInt(summary.totalCompletionTokens) }}</p>
        </div>
      </article>
    </div>

    <section class="panel">
      <div class="panel-head">
        <h3>最近调用记录</h3>
        <span>最多显示最近 {{ recent.length }} 条</span>
      </div>
      <div class="table-wrap">
        <el-table v-loading="loading" :data="recent" empty-text="还没有 AI 调用记录">
          <el-table-column prop="createdAt" label="调用时间" width="168" />
          <el-table-column label="用户" min-width="150">
            <template #default="{ row }">
              <div class="user-mini">
                <strong>{{ row.nickname || '-' }}</strong>
                <span>@{{ row.username || '-' }} · ID {{ row.userId }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="model" label="模型" min-width="130" />
          <el-table-column prop="promptTokens" label="Prompt" width="90" align="right" />
          <el-table-column prop="completionTokens" label="Completion" width="104" align="right" />
          <el-table-column prop="totalTokens" label="Total" width="90" align="right" />
          <el-table-column label="结果" width="90">
            <template #default="{ row }">
              <span class="tag-soft" :class="row.success ? 'tag-success' : 'tag-danger'">
                {{ row.success ? '成功' : '失败' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="errorMessage" label="错误信息" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">{{ row.errorMessage || '-' }}</template>
          </el-table-column>
        </el-table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { fetchAiUsage } from '@/api'

defineProps({
  embedded: { type: Boolean, default: false },
})

const loading = ref(false)
const errorMessage = ref('')
const recent = ref([])
const summary = reactive({
  totalCalls: 0,
  successCount: 0,
  failCount: 0,
  totalPromptTokens: 0,
  totalCompletionTokens: 0,
  totalTokens: 0,
  todayCalls: 0,
})

const successRate = computed(() => {
  if (!summary.totalCalls) return 0
  return Math.round((summary.successCount / summary.totalCalls) * 100)
})

function formatInt(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const data = await fetchAiUsage(50)
    Object.assign(summary, data.summary || {})
    recent.value = data.recent || []
  } catch (error) {
    errorMessage.value = error.message || '加载 AI 用量失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.ai-embedded {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.embedded-heading {
  align-items: center;
  margin-bottom: 2px;
}

.embedded-heading h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 800;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px;
}

.panel-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 16px 18px 10px;
}

.panel-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 750;
}

.panel-head span {
  font-size: 12px;
  color: var(--muted);
}

.user-mini {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.user-mini strong {
  font-size: 13px;
}

.user-mini span {
  font-size: 11px;
  color: var(--muted);
}
</style>
