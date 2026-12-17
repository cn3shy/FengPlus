<template>
  <div class="page-subpage">
    <PageNav title="收支明细" />

    <div class="page logs-content">
      <section class="balance-card">
        <div>
          <p class="balance-label">当前小蜜蜂余额</p>
          <p class="balance-value">{{ balance }} <small>只</small></p>
        </div>
        <span class="balance-icon">🐝</span>
      </section>

      <div v-if="loading && !items.length" class="loading-text">正在加载明细...</div>
      <template v-else-if="items.length">
        <article v-for="log in items" :key="log.id" class="card log-item">
          <span class="log-icon" :class="log.changeValue >= 0 ? 'plus' : 'minus'">
            {{ log.changeValue >= 0 ? '🐝' : '🎁' }}
          </span>
          <div class="log-body">
            <div class="log-top">
              <h3>{{ log.remark || bizLabel(log.bizType) }}</h3>
              <span class="log-change" :class="log.changeValue >= 0 ? 'up' : 'down'">
                {{ log.changeValue > 0 ? '+' : '' }}{{ log.changeValue }}
              </span>
            </div>
            <div class="log-foot">
              <span>{{ bizLabel(log.bizType) }} · 余额 {{ log.balanceAfter }}</span>
              <span>{{ formatDateTimeShort(log.createdAt) }}</span>
            </div>
          </div>
        </article>

        <button v-if="hasMore" type="button" class="load-more" :disabled="loadingMore" @click="loadMore">
          {{ loadingMore ? '加载中...' : '加载更多' }}
        </button>
        <p v-else class="no-more">已经到底啦</p>
      </template>
      <div v-else class="card empty-block">
        <span class="empty-icon">🐝</span>
        <strong>还没有收支记录</strong>
        <span>记录三餐完成任务，就能获得小蜜蜂啦</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { showToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import { fetchBalance, fetchPointsLogs } from '@/api'
import { formatDateTimeShort } from '@/utils'

const balance = ref(0)
const items = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const loading = ref(true)
const loadingMore = ref(false)

const hasMore = computed(() => items.value.length < total.value)

const bizLabels = {
  TASK: '任务奖励',
  TASK_REVOKE: '任务奖励收回',
  EXCHANGE: '兑换商品',
  GACHA: '祈愿消耗',
  EXCHANGE_REFUND: '订单退款',
  ADMIN_ADJUST: '管理员调整',
}

function bizLabel(type) {
  return bizLabels[type] || '小蜜蜂变动'
}

async function load(reset = false) {
  if (reset) loading.value = true
  try {
    const [logData, balanceData] = await Promise.all([
      fetchPointsLogs(page.value, size),
      reset ? fetchBalance() : Promise.resolve(null),
    ])
    total.value = logData.total || 0
    if (reset) {
      items.value = logData.items || []
      if (balanceData) balance.value = balanceData.balance || 0
    } else {
      items.value.push(...(logData.items || []))
    }
  } catch (error) {
    showToast(error.message || '加载收支明细失败')
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

function loadMore() {
  if (loadingMore.value || !hasMore.value) return
  loadingMore.value = true
  page.value += 1
  load()
}

onMounted(() => load(true))
</script>

<style scoped>
.logs-content {
  padding-top: 12px;
}

.balance-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px;
  border-radius: 22px;
  background: linear-gradient(135deg, #ffd76e 0%, #f1a638 100%);
  color: #3c2a12;
  margin-bottom: 14px;
  box-shadow: 0 14px 28px rgba(217, 130, 43, 0.2);
}

.balance-label {
  margin: 0;
  font-size: 12px;
  font-weight: 650;
  color: #73542b;
}

.balance-value {
  margin: 3px 0 0;
  font-size: 32px;
  line-height: 1.15;
  font-weight: 850;
}

.balance-value small {
  font-size: 13px;
  font-weight: 650;
}

.balance-icon {
  width: 50px;
  height: 50px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.5);
  font-size: 26px;
}

.loading-text {
  text-align: center;
  padding: 34px;
  color: var(--muted);
}

.log-item {
  display: flex;
  gap: 12px;
  padding: 13px;
  border-radius: 17px;
  box-shadow: none;
  margin-bottom: 9px;
}

.log-icon {
  width: 40px;
  height: 40px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 19px;
  flex-shrink: 0;
}

.log-icon.plus { background: #fff2cf; }
.log-icon.minus { background: #ffe7e1; }

.log-body {
  flex: 1;
  min-width: 0;
}

.log-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.log-top h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-change {
  font-size: 16px;
  font-weight: 820;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.log-change.up { color: var(--amber-dark); }
.log-change.down { color: var(--rose); }

.log-foot {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 3px;
  font-size: 11px;
  color: var(--muted);
}

.load-more {
  width: 100%;
  padding: 11px;
  border-radius: 14px;
  border: 1px solid var(--line-strong);
  background: var(--surface);
  color: var(--ink-soft);
  font-size: 13px;
  font-weight: 650;
}

.no-more {
  text-align: center;
  color: var(--muted);
  font-size: 12px;
  margin: 16px 0;
}
</style>
