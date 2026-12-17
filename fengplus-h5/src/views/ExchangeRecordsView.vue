<template>
  <div class="page-subpage">
    <PageNav title="兑换记录" />

    <div class="page orders-content">
      <div v-if="loading && !items.length" class="loading-text">正在加载兑换记录...</div>
      <template v-else-if="items.length">
        <article v-for="order in items" :key="order.id" class="card order-card">
          <div class="order-thumb">
            <img
              v-if="order.goodsImageUrl && !broken[order.id]"
              :src="order.goodsImageUrl"
              :alt="order.goodsName"
              @error="broken[order.id] = true"
            />
            <span v-else>🎁</span>
          </div>
          <div class="order-body">
            <div class="order-top">
              <div class="order-title">
                <h3>{{ order.goodsName || '兑换商品' }}</h3>
                <span v-if="order.source === 'GACHA'" class="source-tag">✦ 祈愿获得</span>
              </div>
              <span class="status-tag" :class="`status-${order.status.toLowerCase()}`">
                {{ statusLabel(order.status) }}
              </span>
            </div>
            <p class="order-no">订单号 {{ order.orderNo }}</p>
            <p v-if="order.remark" class="order-remark">备注：{{ order.remark }}</p>
            <div class="order-foot">
              <span class="cost-group">
                <span class="cost">🐝 {{ order.pointsCost }} 小蜜蜂</span>
                <span v-if="showOriginalCost(order)" class="original-cost">
                  原价 {{ order.originalPointsCost }}
                </span>
              </span>
              <span class="time">{{ formatDateTimeShort(order.createdAt) }}</span>
            </div>
          </div>
        </article>

        <button v-if="hasMore" type="button" class="load-more" :disabled="loadingMore" @click="loadMore">
          {{ loadingMore ? '加载中...' : '加载更多' }}
        </button>
        <p v-else class="no-more">已经到底啦</p>
      </template>
      <div v-else class="card empty-block">
        <span class="empty-icon">🧾</span>
        <strong>还没有兑换记录</strong>
        <span>去商城看看有什么喜欢的好礼吧</span>
        <router-link to="/shop" class="empty-link">去逛逛</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import { fetchMyExchanges } from '@/api'
import { formatDateTimeShort } from '@/utils'

const items = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(true)
const loadingMore = ref(false)
const broken = reactive({})

const hasMore = computed(() => items.value.length < total.value)

const statusLabels = {
  PENDING: '待发放',
  DELIVERED: '已发放',
  CANCELLED: '已作废',
}

function statusLabel(status) {
  return statusLabels[status] || status
}

function showOriginalCost(order) {
  return (
    order.source === 'GACHA' &&
    Number(order.originalPointsCost) > Number(order.pointsCost)
  )
}

async function load(reset = false) {
  if (reset) {
    loading.value = true
  }
  try {
    const data = await fetchMyExchanges(page.value, size)
    total.value = data.total || 0
    if (reset) {
      items.value = data.items || []
    } else {
      items.value.push(...(data.items || []))
    }
  } catch (error) {
    showToast(error.message || '加载兑换记录失败')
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
.orders-content {
  padding-top: 12px;
}

.loading-text {
  text-align: center;
  padding: 36px;
  color: var(--muted);
}

.order-card {
  display: flex;
  gap: 12px;
  padding: 12px;
  border-radius: 18px;
  box-shadow: none;
  margin-bottom: 10px;
}

.order-thumb {
  width: 62px;
  height: 62px;
  border-radius: 14px;
  background: linear-gradient(145deg, #fff2d8, #ffe4ba);
  display: grid;
  place-items: center;
  font-size: 28px;
  overflow: hidden;
  flex-shrink: 0;
}

.order-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.order-body {
  flex: 1;
  min-width: 0;
}

.order-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.order-title {
  display: flex;
  flex: 1;
  align-items: center;
  min-width: 0;
  gap: 6px;
}

.order-top h3 {
  margin: 0;
  font-size: 14.5px;
  font-weight: 750;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-tag {
  flex-shrink: 0;
  padding: 2px 6px;
  border-radius: 999px;
  background: linear-gradient(135deg, #fff0bd, #f8d77c);
  color: #8b5b0d;
  font-size: 9.5px;
  font-weight: 800;
}

.status-tag {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 750;
  white-space: nowrap;
}

.status-pending {
  background: #fff1d2;
  color: #a96c16;
}

.status-delivered {
  background: var(--green-soft);
  color: var(--green);
}

.status-cancelled {
  background: #f1ece6;
  color: #978674;
}

.order-no {
  margin: 3px 0 0;
  font-size: 11px;
  color: var(--muted);
  font-variant-numeric: tabular-nums;
}

.order-remark {
  margin: 4px 0 0;
  font-size: 11.5px;
  color: var(--ink-soft);
}

.order-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 7px;
  font-size: 11.5px;
}

.cost {
  color: var(--amber-dark);
  font-weight: 750;
}

.cost-group {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.original-cost {
  color: var(--muted);
  font-size: 10px;
  text-decoration: line-through;
}

.time {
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
  margin-top: 4px;
}

.no-more {
  text-align: center;
  color: var(--muted);
  font-size: 12px;
  margin: 16px 0;
}

.empty-link {
  margin-top: 6px;
  padding: 8px 18px;
  border-radius: 999px;
  background: var(--surface-warm);
  color: var(--amber-dark);
  font-size: 13px;
  font-weight: 700;
}
</style>
