<template>
  <div class="page page-with-nav">
    <header class="hero-header">
      <div>
        <p class="hero-eyebrow">小蜜蜂换来小确幸</p>
        <h1 class="hero-title">兑换商店</h1>
      </div>
      <router-link to="/shop/orders" class="orders-link">
        兑换记录 <van-icon name="arrow" />
      </router-link>
    </header>

    <section class="balance-banner">
      <div class="balance-main">
        <span class="balance-bee">🐝</span>
        <div>
          <p class="balance-label">我的小蜜蜂</p>
          <p class="balance-value">{{ balance }} <small>只</small></p>
        </div>
      </div>
      <router-link to="/tasks" class="balance-action">
        做任务赚小蜜蜂 <van-icon name="arrow" />
      </router-link>
    </section>

    <GachaWish
      :gacha="gacha"
      :balance="balance"
      :loading="gachaLoading"
      :error="gachaError"
      @drawn="handleGachaDrawn"
      @refresh="loadGacha"
    />

    <div class="section-title-row">
      <h2 class="section-title">在售好物</h2>
      <span class="muted goods-count">{{ goods.length }} 件商品</span>
    </div>

    <div v-if="loading" class="loading-text">正在加载商品...</div>
    <div v-else-if="goods.length" class="goods-grid">
      <article v-for="item in goods" :key="item.id" class="card goods-card">
        <div class="goods-cover">
          <img
            v-if="item.imageUrl && !broken[item.id]"
            :src="item.imageUrl"
            :alt="item.name"
            loading="lazy"
            @error="markBroken(item.id)"
          />
          <span v-else class="cover-fallback">{{ fallbackIcon(item.id) }}</span>
          <span v-if="item.stock === 0" class="sold-out">已售罄</span>
        </div>
        <div class="goods-body">
          <h3>{{ item.name }}</h3>
          <p class="goods-desc">{{ item.description || '用努力换来的小奖励' }}</p>
          <div class="goods-foot">
            <span class="price">🐝 {{ item.price }}</span>
            <span class="stock">{{ stockText(item.stock) }}</span>
          </div>
          <button
            type="button"
            class="redeem-btn"
            :disabled="item.stock === 0 || balance < item.price || redeemingId === item.id"
            @click="redeem(item)"
          >
            {{ buttonText(item) }}
          </button>
        </div>
      </article>
    </div>
    <div v-else class="card empty-block">
      <span class="empty-icon">🎁</span>
      <strong>商店暂时没有上架商品</strong>
      <span>先去完成任务攒些小蜜蜂吧</span>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import GachaWish from '@/components/GachaWish.vue'
import { createExchange, fetchBalance, fetchGacha, fetchGoods } from '@/api'

const loading = ref(true)
const gachaLoading = ref(true)
const gachaError = ref('')
const balance = ref(0)
const goods = ref([])
const gacha = ref(null)
const redeemingId = ref(null)
const broken = reactive({})

const fallbackIcons = ['🎁', '🍯', '☕', '🧸', '📒', '🍪', '🌿']

function fallbackIcon(id) {
  return fallbackIcons[Number(id) % fallbackIcons.length] || '🎁'
}

function markBroken(id) {
  broken[id] = true
}

function stockText(stock) {
  if (stock === -1) return '库存不限'
  if (stock <= 0) return '暂时缺货'
  return `剩余 ${stock} 件`
}

function buttonText(item) {
  if (redeemingId.value === item.id) return '兑换中...'
  if (item.stock === 0) return '已售罄'
  if (balance.value < item.price) return `还差 ${item.price - balance.value} 只`
  return '立即兑换'
}

async function load() {
  loading.value = true
  const gachaTask = loadGacha()
  try {
    const [goodsData, balanceData] = await Promise.all([fetchGoods(), fetchBalance()])
    goods.value = goodsData || []
    balance.value = balanceData.balance || 0
  } catch (error) {
    showToast(error.message || '加载商店失败')
  } finally {
    loading.value = false
  }
  await gachaTask
}

async function loadGacha() {
  gachaLoading.value = true
  gachaError.value = ''
  try {
    gacha.value = await fetchGacha()
  } catch (error) {
    gacha.value = null
    gachaError.value = error.message || '祈愿信息加载失败'
  } finally {
    gachaLoading.value = false
  }
}

async function refreshGoods() {
  try {
    goods.value = (await fetchGoods()) || []
  } catch (error) {
    showToast(error.message || '刷新商品失败')
  }
}

async function handleGachaDrawn(result) {
  if (typeof result?.balance === 'number') {
    balance.value = result.balance
  }
  await Promise.all([refreshGoods(), loadGacha()])
}

async function redeem(item) {
  if (redeemingId.value) return
  if (balance.value < item.price) {
    showToast('小蜜蜂不够，先去完成任务吧')
    return
  }
  try {
    await showConfirmDialog({
      title: '确认兑换',
      message: `将花费 ${item.price} 只小蜜蜂兑换「${item.name}」，兑换后可在兑换记录中查看状态。`,
      confirmButtonText: '确认兑换',
    })
  } catch {
    return
  }
  redeemingId.value = item.id
  try {
    await createExchange(item.id)
    showToast('兑换成功，等待管理员发放')
    await load()
  } catch (error) {
    showToast(error.message || '兑换失败')
  } finally {
    redeemingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.orders-link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 7px 11px;
  border-radius: 999px;
  background: var(--surface);
  border: 1px solid var(--line);
  color: var(--ink-soft);
  font-size: 12.5px;
  font-weight: 650;
  white-space: nowrap;
}

.balance-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px;
  border-radius: 22px;
  background:
    radial-gradient(circle at 100% 0%, rgba(255, 255, 255, 0.35), transparent 45%),
    linear-gradient(135deg, #ffd76e 0%, #f1a638 100%);
  color: #3c2a12;
  box-shadow: 0 14px 30px rgba(217, 130, 43, 0.22);
}

.balance-main {
  display: flex;
  align-items: center;
  gap: 11px;
}

.balance-bee {
  width: 46px;
  height: 46px;
  border-radius: 15px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.55);
  font-size: 25px;
}

.balance-label {
  margin: 0;
  font-size: 11.5px;
  font-weight: 650;
  color: #73542b;
}

.balance-value {
  margin: 0;
  font-size: 26px;
  line-height: 1.15;
  font-weight: 850;
  letter-spacing: -0.02em;
}

.balance-value small {
  font-size: 12px;
  font-weight: 650;
}

.balance-action {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 8px 10px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.42);
  font-size: 11.5px;
  font-weight: 750;
  white-space: nowrap;
}

.goods-count {
  font-size: 12px;
}

.loading-text {
  text-align: center;
  padding: 34px;
  color: var(--muted);
}

.goods-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.goods-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 20px;
  box-shadow: 0 8px 20px rgba(96, 63, 22, 0.06);
}

.goods-cover {
  position: relative;
  aspect-ratio: 1.15;
  display: grid;
  place-items: center;
  background: linear-gradient(145deg, #fff2d8, #ffe4ba);
  overflow: hidden;
}

.goods-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-fallback {
  font-size: 42px;
  filter: drop-shadow(0 4px 6px rgba(133, 85, 22, 0.16));
}

.sold-out {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(43, 33, 24, 0.72);
  color: #fff;
  font-size: 10.5px;
  font-weight: 700;
}

.goods-body {
  padding: 11px 11px 12px;
  display: flex;
  flex-direction: column;
  flex: 1;
}

.goods-body h3 {
  margin: 0;
  font-size: 14.5px;
  font-weight: 780;
  line-height: 1.35;
}

.goods-desc {
  margin: 4px 0 9px;
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 34px;
}

.goods-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
  margin-top: auto;
}

.price {
  font-size: 14px;
  font-weight: 800;
  color: var(--amber-dark);
  white-space: nowrap;
}

.stock {
  font-size: 10.5px;
  color: var(--muted);
  white-space: nowrap;
}

.redeem-btn {
  width: 100%;
  margin-top: 9px;
  min-height: 36px;
  border: 0;
  border-radius: 11px;
  background: linear-gradient(135deg, #f3b24a, #d9822b);
  color: #fffdf8;
  font-size: 12.5px;
  font-weight: 750;
}

.redeem-btn:disabled {
  background: #f1e3cf;
  color: #ad987f;
}
</style>
