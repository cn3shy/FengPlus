<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>兑换订单</h1>
        <p>用户下单后会自动通知系统邮箱；作废会退还小蜜蜂并恢复库存。</p>
      </div>
    </div>

    <section class="panel">
      <div class="toolbar orders-toolbar">
        <el-select v-model="query.status" placeholder="全部状态" style="width: 140px" @change="search">
          <el-option label="全部状态" value="" />
          <el-option label="待发放" value="PENDING" />
          <el-option label="已发放" value="DELIVERED" />
          <el-option label="已作废" value="CANCELLED" />
        </el-select>
        <el-input
          v-model="query.keyword"
          placeholder="搜索订单号、用户或商品"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="search">搜索</el-button>
        <div class="spacer"></div>
        <span class="total-text">共 {{ total }} 条订单</span>
      </div>

      <div class="table-wrap">
        <el-table v-loading="loading" :data="items" empty-text="没有找到兑换订单">
          <el-table-column prop="orderNo" label="订单号" width="180" />
          <el-table-column label="用户" min-width="150">
            <template #default="{ row }">
              <div class="user-mini">
                <strong>{{ row.nickname || '-' }}</strong>
                <span>@{{ row.username || '-' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="商品" min-width="170">
            <template #default="{ row }">
              <div class="goods-cell">
                <img
                  v-if="row.goodsImageUrl"
                  :src="row.goodsImageUrl"
                  class="thumb-img small"
                  :alt="row.goodsName"
                />
                <span v-else class="thumb-placeholder small">🎁</span>
                <span>{{ row.goodsName || '-' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="来源" width="96">
            <template #default="{ row }">
              <span class="tag-soft" :class="row.source === 'GACHA' ? 'tag-wish' : ''">
                {{ row.source === 'GACHA' ? '祈愿获得' : '兑换' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="消耗小蜜蜂" width="110" align="right">
            <template #default="{ row }">
              <strong class="cost-num">🐝 {{ row.pointsCost }}</strong>
              <span
                v-if="row.source === 'GACHA' && row.originalPointsCost > row.pointsCost"
                class="original-cost"
              >
                原价 {{ row.originalPointsCost }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="tag-soft" :class="statusClass(row.status)">{{ statusLabel(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="通知" width="154">
            <template #default="{ row }">
              <div v-if="row.mailStatus" class="mail-state-cell">
                <el-tooltip
                  v-if="row.mailStatus === 'FAILED'"
                  :content="row.mailError || '通知邮件发送失败'"
                  placement="top"
                >
                  <span class="tag-soft tag-danger">发送失败</span>
                </el-tooltip>
                <span v-else class="tag-soft" :class="mailStatusClass(row.mailStatus)">
                  {{ mailStatusLabel(row.mailStatus) }}
                </span>
                <el-button
                  v-if="!isMailBusy(row)"
                  link
                  type="primary"
                  size="small"
                  @click="resend(row)"
                >
                  重发
                </el-button>
              </div>
              <span v-else class="muted-dash">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="兑换时间" width="168" />
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button link type="primary" size="small" @click="deliver(row)">
                  标记已发放
                </el-button>
                <el-button link type="danger" size="small" @click="cancel(row)">作废</el-button>
              </template>
              <span v-else class="muted-dash">-</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination-row">
        <el-pagination
          v-model:current-page="query.page"
          :page-size="query.size"
          :total="total"
          layout="total, prev, pager, next"
          background
          @current-change="load"
        />
      </div>
    </section>

  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelOrder,
  deliverOrder,
  fetchOrders,
  resendOrderMail,
} from '@/api'

const loading = ref(false)
const items = ref([])
const total = ref(0)
let pollTimer = null

const query = reactive({
  status: '',
  keyword: '',
  page: 1,
  size: 10,
})

const statusLabels = {
  PENDING: '待发放',
  DELIVERED: '已发放',
  CANCELLED: '已作废',
}

const mailLabels = {
  PENDING: '待发送',
  SENDING: '发送中',
  SENT: '已发送',
  FAILED: '发送失败',
}

function statusLabel(status) {
  return statusLabels[status] || status
}

function statusClass(status) {
  if (status === 'DELIVERED') return 'tag-success'
  if (status === 'CANCELLED') return 'tag-muted'
  return ''
}

function mailStatusLabel(status) {
  return mailLabels[status] || '未发送'
}

function mailStatusClass(status) {
  if (status === 'SENT') return 'tag-success'
  if (status === 'PENDING' || status === 'SENDING') return ''
  if (status === 'FAILED') return 'tag-danger'
  return 'tag-muted'
}

function isMailBusy(row) {
  return row.mailStatus === 'PENDING' || row.mailStatus === 'SENDING'
}

async function load() {
  loading.value = true
  try {
    const data = await fetchOrders(query)
    items.value = data.items || []
    total.value = data.total || 0
    syncPolling()
  } catch (error) {
    ElMessage.error(error.message || '加载兑换订单失败')
  } finally {
    loading.value = false
  }
}

function syncPolling() {
  const shouldPoll = items.value.some(isMailBusy)
  if (shouldPoll && !pollTimer) {
    pollTimer = window.setInterval(() => load(), 4000)
  } else if (!shouldPoll && pollTimer) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

function search() {
  query.page = 1
  load()
}

async function deliver(row) {
  try {
    await ElMessageBox.confirm(
      `确认将订单 ${row.orderNo}（${row.goodsName}）标记为已发放吗？`,
      '标记已发放',
      { confirmButtonText: '确认发放', cancelButtonText: '取消', type: 'info' },
    )
  } catch {
    return
  }
  try {
    await deliverOrder(row.id)
    ElMessage.success('订单已标记为已发放')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '发放订单失败')
  }
}

async function resend(row) {
  try {
    await ElMessageBox.confirm(
      `将向系统配置的通知邮箱重新发送订单 ${row.orderNo} 的新订单通知，确定继续吗？`,
      '重发订单通知',
      { confirmButtonText: '确认发送', cancelButtonText: '取消', type: 'info' },
    )
  } catch {
    return
  }
  try {
    await resendOrderMail(row.id)
    ElMessage.success('邮件已进入发送队列')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '发送邮件失败')
  }
}

async function cancel(row) {
  try {
    await ElMessageBox.confirm(
      `作废订单 ${row.orderNo} 会退还 ${row.pointsCost} 只小蜜蜂给用户 ${
        row.nickname || row.username || ''
      }，确定作废吗？`,
      '作废订单',
      { confirmButtonText: '作废并退款', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await cancelOrder(row.id)
    ElMessage.success('订单已作废，小蜜蜂已退还')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '作废订单失败')
  }
}

onMounted(() => {
  load()
})

onBeforeUnmount(() => {
  if (pollTimer) window.clearInterval(pollTimer)
})
</script>

<style scoped>
.orders-toolbar {
  padding: 16px 16px 12px;
}

.total-text {
  font-size: 12.5px;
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
  font-size: 11.5px;
  color: var(--muted);
}

.goods-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.thumb-img.small,
.thumb-placeholder.small {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  font-size: 17px;
  flex-shrink: 0;
}

.cost-num {
  color: var(--amber-dark);
  font-weight: 750;
  font-variant-numeric: tabular-nums;
}

.original-cost {
  display: block;
  margin-top: 2px;
  color: var(--muted);
  font-size: 10.5px;
  text-decoration: line-through;
}

.tag-wish {
  background: #fff0c9;
  color: #8b5a14;
}

.mail-state-cell {
  display: flex;
  align-items: center;
  gap: 5px;
}

.muted-dash {
  color: var(--muted);
  font-size: 12px;
}
</style>
