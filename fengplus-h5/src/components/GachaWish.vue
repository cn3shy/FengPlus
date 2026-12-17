<template>
  <section v-if="loading" class="wish-entry wish-entry-placeholder">
    <div class="placeholder-orbit" aria-hidden="true"></div>
    <div>
      <p class="wish-kicker">✦ 小蜜蜂祈愿</p>
      <h2>星轨正在连接</h2>
      <p class="wish-desc">正在读取今日在售奖池...</p>
    </div>
  </section>

  <section v-else-if="error" class="wish-entry wish-entry-error">
    <div>
      <p class="wish-kicker">✦ 小蜜蜂祈愿</p>
      <h2>祈愿暂不可用</h2>
      <p class="wish-desc">{{ error }}</p>
    </div>
    <button type="button" class="wish-outline-btn" @click="emit('refresh')">重新连接</button>
  </section>

  <section v-else class="wish-entry" :class="{ unavailable: !canDraw }">
    <div class="entry-stars" aria-hidden="true">
      <span v-for="index in 8" :key="index" :class="`entry-star star-${index}`">✦</span>
    </div>
    <div class="entry-orbit" aria-hidden="true">
      <span class="orbit-ring orbit-ring-outer"></span>
      <span class="orbit-ring orbit-ring-inner"></span>
      <span class="orbit-core">✦</span>
    </div>

    <div class="entry-copy">
      <p class="wish-kicker">✦ 小蜜蜂祈愿</p>
      <h2>星辉落入今日签</h2>
      <p class="wish-desc">消耗 {{ drawCost || 2 }} 只小蜜蜂，从在售奖池随机获得一件好礼</p>
      <div class="wish-meta">
        <span>🐝 {{ drawCost || 2 }} / 次</span>
        <span>奖池 {{ poolCount }} 件</span>
      </div>
    </div>

    <div class="entry-actions">
      <button type="button" class="wish-primary-btn" :disabled="!canDraw" @click="confirmDraw">
        <span class="button-star">✦</span>
        {{ entryButtonText }}
      </button>
    </div>
  </section>

  <Teleport to="body">
    <div
      v-if="visible"
      class="wish-overlay"
      :class="`phase-${phase}`"
      role="dialog"
      aria-modal="true"
      aria-label="小蜜蜂祈愿"
      @click.self="closeOverlay"
    >
      <div class="wish-stage">
        <div class="stage-sky" aria-hidden="true">
          <span v-for="index in 12" :key="index" :class="`stage-star stage-star-${index}`">✦</span>
          <span class="meteor meteor-one"></span>
          <span class="meteor meteor-two"></span>
        </div>

        <button
          v-if="phase !== 'wishing'"
          type="button"
          class="overlay-close"
          aria-label="关闭祈愿"
          @click="closeOverlay"
        >
          ×
        </button>

        <div
          v-if="phase === 'wishing'"
          ref="wishPanelRef"
          class="wishing-panel"
          :class="`stage-${animationStage}`"
          :style="wishStyle"
        >
          <div class="wish-cosmos" aria-hidden="true">
            <span class="cosmos-rift cosmos-rift-one"></span>
            <span class="cosmos-rift cosmos-rift-two"></span>

            <div class="cosmos-planet">
              <span class="planet-aura"></span>
              <span class="planet-ring planet-ring-back"></span>
              <span class="planet-shell"></span>
              <span class="planet-ring planet-ring-front"></span>
              <span class="planet-core"></span>
              <span class="ring-release"></span>
              <span class="planet-orbit-plane">
                <span class="ring-orbit ring-orbit-one"></span>
                <span class="ring-orbit ring-orbit-two"></span>
              </span>
            </div>

            <div class="falling-star">
              <span class="star-aura"></span>
              <span class="star-trail"></span>
              <span class="star-streak star-streak-one"></span>
              <span class="star-streak star-streak-two"></span>
              <span class="star-core">✦</span>
            </div>

            <div ref="impactFieldRef" class="impact-field">
              <span class="impact-bloom"></span>
              <span class="impact-flash"></span>
              <span class="impact-flare"></span>
              <span class="impact-rays"></span>
              <span class="impact-wave impact-wave-one"></span>
              <span class="impact-wave impact-wave-two"></span>
              <span class="impact-wave impact-wave-three"></span>
              <span class="impact-residue"></span>
              <span
                v-for="index in 18"
                :key="index"
                class="impact-spark"
                :style="{
                  '--spark-angle': `${index * 20}deg`,
                  '--spark-distance': `${118 + (index % 4) * 17}px`,
                  '--spark-delay': `${(index % 3) * 0.035}s`,
                }"
              >
                ✦
              </span>
            </div>
            <span class="impact-screen-flash"></span>
          </div>

          <div class="wishing-copy">
            <p class="wish-kicker">✦ 祈愿中</p>
            <h2>{{ wishTitle }}</h2>
            <p>{{ wishDescription }}</p>
            <span class="wishing-cost">
              本次祈愿 · {{ resultCost || pendingCost || drawCost }} 只小蜜蜂
            </span>
          </div>
        </div>

        <div v-else-if="phase === 'result' && result" class="result-panel">
          <div class="result-cosmos" aria-hidden="true">
            <span class="result-bloom"></span>
            <span class="result-halo result-halo-one"></span>
            <span class="result-halo result-halo-two"></span>
            <span class="result-rays"></span>
            <span
              v-for="index in 18"
              :key="index"
              class="result-spark"
              :style="{
                '--particle-angle': `${index * 20}deg`,
                '--particle-distance': `${118 + (index % 3) * 28}px`,
                '--particle-delay': `${(index % 4) * 0.07}s`,
              }"
            >
              ✦
            </span>
          </div>
          <p class="result-kicker">✦ 祈愿所得 ✦</p>
          <div class="result-card">
            <div class="result-cover">
              <img
                v-if="result.goodsImageUrl && !resultImageBroken"
                :src="result.goodsImageUrl"
                :alt="result.goodsName"
                @error="resultImageBroken = true"
              />
              <span v-else class="result-fallback">🎁</span>
            </div>
            <div class="result-copy">
              <span class="result-stars" aria-hidden="true">✦ ✦ ✦</span>
              <h2>{{ result.goodsName }}</h2>
              <p>{{ result.goodsDescription || '一份来自星辉的小惊喜' }}</p>
              <div class="result-details">
                <span>本次消耗 🐝 {{ result.cost }}</span>
                <span v-if="result.originalPrice > result.cost">原价 {{ result.originalPrice }}</span>
              </div>
              <p class="result-order">已加入兑换记录 · {{ result.orderNo }}</p>
            </div>
          </div>
          <div class="result-actions">
            <button type="button" class="wish-outline-btn" @click="closeOverlay">收下好礼</button>
            <button
              type="button"
              class="wish-primary-btn"
              :disabled="!canDraw"
              @click="confirmDraw"
            >
              <span class="button-star">✦</span>
              {{ canDraw ? `再祈愿一次 · ${drawCost} 只` : drawDisabledReason }}
            </button>
          </div>
          <p class="result-balance">当前余额 {{ balance }} 只小蜜蜂</p>
        </div>

        <div v-else class="error-panel">
          <span class="error-star" aria-hidden="true">✦</span>
          <p class="wish-kicker">✦ 祈愿中断</p>
          <h2>星轨暂时失联</h2>
          <p>{{ errorMessage }}</p>
          <p class="error-note">重试会沿用本次请求编号，不会重复扣费。</p>
          <div class="result-actions">
            <button type="button" class="wish-outline-btn" @click="closeOverlay">稍后再试</button>
            <button type="button" class="wish-primary-btn" @click="retryDraw">
              <span class="button-star">✦</span>
              继续本次祈愿
            </button>
          </div>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { drawGacha } from '@/api'

const props = defineProps({
  gacha: { type: Object, default: null },
  balance: { type: Number, default: 0 },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['drawn', 'refresh'])

const visible = ref(false)
const phase = ref('wishing')
const drawing = ref(false)
const openingConfirm = ref(false)
const pendingRequestId = ref('')
const pendingCost = ref(0)
const result = ref(null)
const resultCost = ref(0)
const resultImageBroken = ref(false)
const errorMessage = ref('')
const animationStage = ref('launch')
const wishPanelRef = ref(null)
const impactFieldRef = ref(null)
const trailAngles = ref({ start: -79, mid: -79, end: -79 })
let previousBodyOverflow = ''

const enabled = computed(() => Boolean(props.gacha?.enabled))
const drawCost = computed(() => {
  const cost = Number(props.gacha?.drawCost)
  return Number.isFinite(cost) && cost > 0 ? cost : 0
})
const poolCount = computed(() => {
  const count = Number(props.gacha?.poolCount)
  if (Number.isFinite(count)) return count
  return Array.isArray(props.gacha?.prizes) ? props.gacha.prizes.length : 0
})
const wishTitle = computed(() => {
  if (animationStage.value === 'launch') return '星环正在蓄辉'
  if (animationStage.value === 'falling') return '祈愿之星启程'
  return '星辉落地'
})
const wishDescription = computed(() => {
  if (animationStage.value === 'launch') {
    return '星球与星环正汇聚星辉，唤醒今日的祈愿之星...'
  }
  if (animationStage.value === 'falling') {
    return '一颗星正脱离星环，沿着星轨坠向人间...'
  }
  return '命运之星已经落入掌心，星辉正在凝聚好礼...'
})
const wishStyle = computed(() => ({
  '--trail-start-angle': `${trailAngles.value.start}deg`,
  '--trail-mid-angle': `${trailAngles.value.mid}deg`,
  '--trail-end-angle': `${trailAngles.value.end}deg`,
}))

const drawDisabledReason = computed(() => {
  if (props.loading || props.error) return '祈愿暂不可用'
  if (!enabled.value) return '祈愿暂未开启'
  if (!drawCost.value) return '消耗配置异常'
  if (!poolCount.value) return '奖池正在补充'
  if (props.balance < drawCost.value) {
    return `还差 ${drawCost.value - props.balance} 只小蜜蜂`
  }
  return ''
})

const canDraw = computed(() => !drawDisabledReason.value && !drawing.value)
const entryButtonText = computed(() => {
  if (drawDisabledReason.value) return drawDisabledReason.value
  return `祈愿一次 · ${drawCost.value} 只`
})

function createRequestId() {
  if (globalThis.crypto?.randomUUID) {
    return globalThis.crypto.randomUUID()
  }
  return `gacha-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`
}

function prefersReducedMotion() {
  return Boolean(window.matchMedia?.('(prefers-reduced-motion: reduce)').matches)
}

function delay(milliseconds) {
  return new Promise((resolve) => window.setTimeout(resolve, milliseconds))
}

function reverseTrailAngle(from, to) {
  return Math.atan2(from.y - to.y, from.x - to.x) * (180 / Math.PI)
}

function measureTrailAngles() {
  const panel = wishPanelRef.value
  const impact = impactFieldRef.value
  if (!panel || !impact) return
  const panelRect = panel.getBoundingClientRect()
  const impactRect = impact.getBoundingClientRect()
  const start = {
    x: panelRect.left + panelRect.width * 0.5 + 66,
    y: panelRect.top + panelRect.height * 0.12 + 48,
  }
  const middle = {
    x: panelRect.left + panelRect.width * 0.55 + 20,
    y: panelRect.top + panelRect.height * 0.34,
  }
  const end = {
    x: panelRect.left + panelRect.width * 0.5,
    y: impactRect.top,
  }
  trailAngles.value = {
    start: Number(reverseTrailAngle(start, middle).toFixed(2)),
    mid: Number(reverseTrailAngle(middle, end).toFixed(2)),
    end: Number(reverseTrailAngle(middle, end).toFixed(2)),
  }
}

async function runWishAnimation() {
  animationStage.value = 'launch'
  if (prefersReducedMotion()) {
    animationStage.value = 'settled'
    return
  }
  await nextTick()
  measureTrailAngles()
  await delay(650)
  animationStage.value = 'falling'
  await delay(1180)
  animationStage.value = 'impact'
  await delay(960)
  animationStage.value = 'settled'
}

async function confirmDraw() {
  if (openingConfirm.value || drawing.value) return
  if (!canDraw.value) {
    showToast(drawDisabledReason.value || '当前无法祈愿')
    return
  }
  openingConfirm.value = true
  try {
    await showConfirmDialog({
      title: '确认祈愿',
      message: `将消耗 ${drawCost.value} 只小蜜蜂，从 ${poolCount.value} 件在售商品中随机获得一件，确定祈愿吗？`,
      confirmButtonText: `消耗 ${drawCost.value} 只祈愿`,
      cancelButtonText: '再想想',
    })
  } catch {
    openingConfirm.value = false
    return
  }
  openingConfirm.value = false
  await executeDraw()
}

async function executeDraw(forceRetry = false) {
  if (drawing.value) return
  if (!forceRetry && !canDraw.value) return

  if (!pendingRequestId.value) {
    pendingRequestId.value = createRequestId()
  }
  const requestId = pendingRequestId.value

  drawing.value = true
  pendingCost.value = drawCost.value || props.gacha?.drawCost || 0
  result.value = null
  resultImageBroken.value = false
  errorMessage.value = ''
  phase.value = 'wishing'
  visible.value = true

  const [outcome] = await Promise.allSettled([
    drawGacha(requestId),
    runWishAnimation(),
  ])

  if (outcome.status === 'fulfilled') {
    const data = outcome.value || {}
    result.value = data
    resultCost.value = Number(data.cost) || pendingCost.value
    pendingRequestId.value = ''
    phase.value = 'result'
    emit('drawn', data)
  } else {
    errorMessage.value = outcome.reason?.message || '祈愿请求失败，请稍后重试'
    phase.value = 'error'
  }
  drawing.value = false
}

function retryDraw() {
  executeDraw(true)
}

function closeOverlay() {
  if (phase.value === 'wishing' || drawing.value) return
  visible.value = false
}

function handleKeydown(event) {
  if (event.key === 'Escape') closeOverlay()
}

watch(visible, (isVisible) => {
  if (isVisible) {
    previousBodyOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    window.addEventListener('keydown', handleKeydown)
  } else {
    document.body.style.overflow = previousBodyOverflow
    window.removeEventListener('keydown', handleKeydown)
  }
})

onBeforeUnmount(() => {
  document.body.style.overflow = previousBodyOverflow
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
.wish-entry {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  margin-top: 12px;
  padding: 18px;
  border: 1px solid rgba(255, 219, 133, 0.36);
  border-radius: 24px;
  color: #fff8de;
  background:
    radial-gradient(circle at 88% 18%, rgba(255, 224, 142, 0.3), transparent 25%),
    radial-gradient(circle at 18% 0%, rgba(112, 131, 255, 0.3), transparent 32%),
    linear-gradient(140deg, #11172f 0%, #1a2142 48%, #302648 100%);
  box-shadow: 0 16px 34px rgba(28, 27, 58, 0.27);
}

.wish-entry::before,
.wish-entry::after {
  content: '';
  position: absolute;
  pointer-events: none;
}

.wish-entry::before {
  inset: 6px;
  z-index: -1;
  border: 1px solid rgba(255, 226, 151, 0.14);
  border-radius: 19px;
}

.wish-entry::after {
  width: 130px;
  height: 130px;
  right: -45px;
  top: -50px;
  z-index: -1;
  border: 1px solid rgba(255, 222, 134, 0.24);
  border-radius: 50%;
  box-shadow:
    0 0 0 18px rgba(255, 222, 134, 0.04),
    0 0 0 38px rgba(255, 222, 134, 0.025);
}

.wish-entry.unavailable {
  filter: saturate(0.72);
}

.wish-entry-placeholder,
.wish-entry-error {
  min-height: 184px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.placeholder-orbit {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  border: 1px dashed rgba(255, 225, 146, 0.55);
  box-shadow: inset 0 0 28px rgba(255, 221, 129, 0.16);
  flex-shrink: 0;
  animation: slow-spin 5s linear infinite;
}

.entry-copy {
  position: relative;
  z-index: 2;
  max-width: 73%;
}

.wish-kicker {
  margin: 0 0 4px;
  color: #f4d584;
  font-size: 11px;
  font-weight: 750;
  letter-spacing: 0.15em;
}

.wish-entry h2,
.wish-overlay h2 {
  margin: 0;
  font-family: 'STKaiti', 'KaiTi', 'Noto Serif SC', serif;
  letter-spacing: 0.04em;
}

.wish-entry h2 {
  font-size: 21px;
  font-weight: 700;
}

.wish-desc {
  margin: 6px 0 0;
  color: rgba(244, 241, 231, 0.73);
  font-size: 11.5px;
  line-height: 1.55;
}

.wish-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 10px;
}

.wish-meta span {
  padding: 3px 7px;
  border: 1px solid rgba(255, 224, 141, 0.23);
  border-radius: 999px;
  background: rgba(11, 14, 35, 0.35);
  color: #ffe2a0;
  font-size: 9.5px;
  font-weight: 700;
}

.entry-actions {
  position: relative;
  z-index: 2;
  display: flex;
  gap: 8px;
  margin-top: 14px;
}

.wish-primary-btn,
.wish-outline-btn {
  min-height: 42px;
  border-radius: 13px;
  font-size: 12.5px;
  font-weight: 800;
  transition: transform 0.15s ease, opacity 0.15s ease;
}

.wish-primary-btn {
  flex: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  padding: 0 13px;
  border: 1px solid rgba(255, 246, 209, 0.72);
  color: #382508;
  background: linear-gradient(135deg, #fff2b8 0%, #f4cf72 48%, #d99d3e 100%);
  box-shadow:
    0 8px 22px rgba(238, 184, 73, 0.27),
    inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.wish-primary-btn:active:not(:disabled),
.wish-outline-btn:active:not(:disabled) {
  transform: scale(0.98);
}

.wish-primary-btn:disabled {
  opacity: 0.48;
  box-shadow: none;
}

.wish-outline-btn {
  padding: 0 14px;
  border: 1px solid rgba(255, 228, 156, 0.34);
  color: #ffe7ad;
  background: rgba(9, 13, 33, 0.36);
}

.button-star {
  font-size: 15px;
}

.entry-orbit {
  position: absolute;
  z-index: 1;
  width: 122px;
  height: 122px;
  top: 13px;
  right: -14px;
  display: grid;
  place-items: center;
  opacity: 0.68;
  animation: slow-spin 18s linear infinite;
}

.orbit-ring {
  position: absolute;
  border-radius: 50%;
}

.orbit-ring-outer {
  inset: 4px;
  border: 1px solid rgba(255, 225, 146, 0.48);
  box-shadow: inset 0 0 24px rgba(255, 224, 139, 0.1);
}

.orbit-ring-outer::before,
.orbit-ring-outer::after {
  content: '✦';
  position: absolute;
  left: 50%;
  width: 18px;
  height: 18px;
  margin-left: -9px;
  color: #ffe4a0;
  text-align: center;
  font-size: 13px;
  line-height: 18px;
}

.orbit-ring-outer::before { top: -9px; }
.orbit-ring-outer::after { bottom: -9px; }

.orbit-ring-inner {
  inset: 23px;
  border: 1px dashed rgba(255, 225, 146, 0.55);
}

.orbit-core {
  color: #fff0bd;
  font-size: 35px;
  text-shadow: 0 0 20px #f9d77d;
}

.entry-star,
.stage-star {
  position: absolute;
  color: rgba(255, 238, 184, 0.72);
  animation: star-twinkle 2.8s ease-in-out infinite;
}

.entry-star { font-size: 9px; }
.star-1 { left: 44%; top: 12%; animation-delay: 0.2s; }
.star-2 { left: 37%; top: 42%; font-size: 6px; animation-delay: 1.1s; }
.star-3 { left: 59%; top: 67%; animation-delay: 0.7s; }
.star-4 { left: 15%; top: 12%; font-size: 6px; animation-delay: 1.8s; }
.star-5 { left: 68%; top: 36%; animation-delay: 2.2s; }
.star-6 { left: 52%; top: 17%; font-size: 5px; animation-delay: 1.4s; }
.star-7 { left: 80%; top: 74%; font-size: 6px; animation-delay: 0.4s; }
.star-8 { left: 29%; top: 86%; animation-delay: 2.5s; }

.wish-overlay {
  position: fixed;
  inset: 0;
  z-index: 1800;
  overflow: hidden;
  background: rgba(3, 6, 20, 0.88);
  color: #fff8de;
  backdrop-filter: blur(8px);
}

.wish-stage {
  position: relative;
  width: 100%;
  max-width: 480px;
  height: 100%;
  min-height: 100dvh;
  margin: 0 auto;
  overflow: hidden auto;
  isolation: isolate;
  background:
    radial-gradient(circle at 50% 26%, rgba(102, 115, 231, 0.28), transparent 32%),
    radial-gradient(circle at 82% 78%, rgba(239, 173, 72, 0.18), transparent 28%),
    linear-gradient(165deg, #080d22 0%, #111a3a 50%, #241b3d 100%);
}

.wish-stage::before {
  content: '';
  position: fixed;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  background:
    linear-gradient(120deg, transparent 35%, rgba(255, 232, 171, 0.05), transparent 65%);
}

.stage-sky {
  position: absolute;
  inset: 0;
  z-index: -1;
  overflow: hidden;
  pointer-events: none;
}

.stage-star {
  color: rgba(255, 244, 205, 0.84);
  font-size: 10px;
}

.stage-star-1 { left: 8%; top: 10%; animation-delay: 0.2s; }
.stage-star-2 { left: 22%; top: 20%; font-size: 6px; animation-delay: 1.1s; }
.stage-star-3 { left: 76%; top: 12%; animation-delay: 0.7s; }
.stage-star-4 { left: 91%; top: 26%; font-size: 7px; animation-delay: 2s; }
.stage-star-5 { left: 14%; top: 48%; font-size: 6px; animation-delay: 1.6s; }
.stage-star-6 { left: 84%; top: 52%; animation-delay: 0.4s; }
.stage-star-7 { left: 6%; top: 76%; font-size: 7px; animation-delay: 2.4s; }
.stage-star-8 { left: 73%; top: 86%; font-size: 6px; animation-delay: 1.2s; }
.stage-star-9 { left: 32%; top: 8%; font-size: 5px; animation-delay: 2.8s; }
.stage-star-10 { left: 58%; top: 19%; font-size: 5px; animation-delay: 0.9s; }
.stage-star-11 { left: 41%; top: 91%; animation-delay: 1.9s; }
.stage-star-12 { left: 92%; top: 71%; font-size: 5px; animation-delay: 2.2s; }

.meteor {
  position: absolute;
  width: 120px;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255, 240, 194, 0.95));
  transform: rotate(-28deg);
  opacity: 0;
  animation: meteor-fall 5s ease-in-out infinite;
}

.meteor-one { top: 13%; left: -18%; }
.meteor-two { top: 35%; right: -22%; animation-delay: 2.4s; }

.overlay-close {
  position: absolute;
  z-index: 20;
  top: calc(16px + env(safe-area-inset-top, 0px));
  right: 16px;
  width: 38px;
  height: 38px;
  border: 1px solid rgba(255, 230, 164, 0.26);
  border-radius: 50%;
  color: #ffe8ae;
  background: rgba(8, 12, 31, 0.5);
  font-size: 26px;
  font-weight: 300;
  line-height: 1;
  backdrop-filter: blur(6px);
}

.error-panel {
  position: relative;
  z-index: 2;
  width: calc(100% - 28px);
  margin: 68px auto 24px;
  padding: 22px 18px 18px;
  border: 1px solid rgba(255, 222, 141, 0.28);
  border-radius: 26px;
  background:
    radial-gradient(circle at 90% 0%, rgba(255, 220, 128, 0.14), transparent 34%),
    rgba(13, 19, 48, 0.82);
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.35);
  backdrop-filter: blur(14px);
}

.error-panel h2 {
  font-size: 24px;
  font-weight: 700;
}

.error-panel > p {
  margin: 8px 0 0;
  color: rgba(244, 241, 231, 0.68);
  font-size: 12px;
  line-height: 1.65;
}

.wishing-panel {
  --impact-top: 60%;
  position: relative;
  z-index: 2;
  min-height: max(100dvh, 560px);
  overflow: hidden;
  isolation: isolate;
  text-align: center;
}

.wishing-panel.stage-impact {
  animation: ground-shake 0.62s cubic-bezier(0.36, 0.07, 0.19, 0.97) both;
}

.wish-cosmos {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.wish-cosmos::before {
  content: '';
  position: absolute;
  width: min(84vw, 390px);
  height: min(84vw, 390px);
  left: 50%;
  bottom: -34%;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(105, 126, 255, 0.2), transparent 68%);
  transform: translateX(-50%);
  filter: blur(8px);
}

.wish-cosmos::after {
  content: '';
  position: absolute;
  inset: 0;
  opacity: 0.88;
  background-image:
    radial-gradient(circle at 14% 19%, rgba(255, 244, 202, 0.8) 0 1px, transparent 1.5px),
    radial-gradient(circle at 77% 12%, rgba(205, 222, 255, 0.78) 0 1.2px, transparent 1.7px),
    radial-gradient(circle at 88% 38%, rgba(255, 231, 167, 0.68) 0 1px, transparent 1.5px),
    radial-gradient(circle at 23% 45%, rgba(255, 241, 202, 0.58) 0 1px, transparent 1.5px),
    radial-gradient(circle at 68% 56%, rgba(203, 220, 255, 0.65) 0 1px, transparent 1.5px),
    radial-gradient(circle at 8% 72%, rgba(255, 238, 184, 0.62) 0 1.2px, transparent 1.7px),
    radial-gradient(circle at 91% 81%, rgba(213, 222, 255, 0.62) 0 1px, transparent 1.5px);
  animation: cosmos-shimmer 2.2s ease-in-out infinite;
}

.cosmos-rift {
  position: absolute;
  z-index: 0;
  border-radius: 50%;
  opacity: 0.56;
  filter: blur(20px);
  mix-blend-mode: screen;
  pointer-events: none;
}

.cosmos-rift-one {
  --rift-angle: -18deg;
  width: 280px;
  height: 112px;
  left: -116px;
  top: 31%;
  background: radial-gradient(ellipse, rgba(106, 121, 255, 0.42), transparent 68%);
  transform: rotate(var(--rift-angle));
  animation: rift-drift 5.4s ease-in-out infinite;
}

.cosmos-rift-two {
  --rift-angle: 24deg;
  width: 250px;
  height: 128px;
  right: -128px;
  top: 48%;
  background: radial-gradient(ellipse, rgba(236, 170, 92, 0.34), transparent 68%);
  transform: rotate(var(--rift-angle));
  animation: rift-drift 6.2s 0.8s ease-in-out infinite reverse;
}

.impact-screen-flash {
  position: absolute;
  z-index: 8;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(circle at 50% var(--impact-top), rgba(255, 252, 230, 0.94) 0%, rgba(255, 223, 142, 0.42) 9%, transparent 34%);
  opacity: 0;
}

.wishing-panel.stage-impact .impact-screen-flash {
  animation: screen-flash 0.64s ease-out both;
}

.cosmos-planet {
  position: absolute;
  z-index: 2;
  width: 160px;
  height: 160px;
  left: 50%;
  top: 12%;
  margin-left: -80px;
  animation: planet-float 3.2s ease-in-out infinite;
}

.wishing-panel.stage-launch .cosmos-planet {
  animation: planet-charge 0.65s ease-in-out both;
}

.wishing-panel.stage-falling .cosmos-planet {
  animation: planet-recoil 1.18s ease-out both;
}

.wishing-panel.stage-impact .cosmos-planet {
  animation: planet-jolt 0.58s ease-out both;
}

.wishing-panel.stage-settled .cosmos-planet {
  animation: planet-hover 3.4s ease-in-out infinite;
}

.planet-aura {
  position: absolute;
  z-index: 0;
  inset: -44px;
  border-radius: 50%;
  background:
    radial-gradient(circle, rgba(255, 229, 166, 0.18) 0%, rgba(117, 135, 255, 0.2) 40%, transparent 70%);
  filter: blur(4px);
  opacity: 0.42;
  transform: scale(0.86);
}

.wishing-panel.stage-launch .planet-aura {
  animation: planet-aura-charge 0.65s ease-in-out both;
}

.wishing-panel.stage-falling .planet-aura {
  animation: planet-aura-release 1.18s ease-out both;
}

.wishing-panel.stage-impact .planet-aura {
  animation: planet-aura-impact 0.68s ease-out both;
}

.planet-shell {
  position: absolute;
  z-index: 2;
  width: 134px;
  height: 134px;
  left: 13px;
  top: 13px;
  overflow: hidden;
  border: 1px solid rgba(255, 239, 190, 0.48);
  border-radius: 50%;
  background:
    radial-gradient(circle at 34% 28%, rgba(255, 247, 217, 0.9), transparent 10%),
    radial-gradient(ellipse at 67% 64%, rgba(255, 218, 136, 0.58), transparent 26%),
    radial-gradient(ellipse at 28% 68%, rgba(151, 169, 255, 0.52), transparent 34%),
    linear-gradient(145deg, #5564b7 0%, #35377c 46%, #19183d 100%);
  box-shadow:
    0 0 38px rgba(115, 132, 255, 0.38),
    inset -24px -25px 40px rgba(6, 8, 25, 0.58),
    inset 18px 16px 32px rgba(173, 198, 255, 0.24);
}

.planet-shell::before,
.planet-shell::after {
  content: '✦';
  position: absolute;
  color: rgba(255, 242, 202, 0.68);
  text-shadow: 0 0 10px rgba(255, 224, 159, 0.8);
}

.planet-shell::before { top: 38px; right: 24px; font-size: 13px; }
.planet-shell::after { left: 28px; bottom: 25px; font-size: 8px; }

.planet-ring {
  position: absolute;
  z-index: 1;
  width: 208px;
  height: 60px;
  left: -24px;
  top: 48px;
  border: 2px solid rgba(255, 222, 139, 0.74);
  border-radius: 50%;
  box-shadow:
    0 0 18px rgba(255, 217, 128, 0.28),
    inset 0 0 12px rgba(255, 229, 165, 0.18);
  transform: rotate(-16deg);
}

.planet-ring::after {
  content: '';
  position: absolute;
  inset: 5px 8px;
  border: 1px solid rgba(255, 241, 203, 0.35);
  border-radius: 50%;
}

.planet-ring-back {
  opacity: 0.76;
}

.planet-ring-front {
  z-index: 3;
  clip-path: inset(48% 0 0);
}

.planet-core {
  position: absolute;
  z-index: 4;
  width: 66px;
  height: 66px;
  left: 47px;
  top: 47px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 252, 225, 0.92) 0%, rgba(255, 222, 140, 0.52) 24%, transparent 68%);
  filter: blur(2px);
  mix-blend-mode: screen;
  opacity: 0;
}

.wishing-panel.stage-launch .planet-core {
  animation: planet-core-charge 0.65s ease-in-out both;
}

.wishing-panel.stage-falling .planet-core {
  animation: planet-core-release 0.42s ease-out both;
}

.ring-release {
  position: absolute;
  z-index: 5;
  width: 54px;
  height: 54px;
  left: 53px;
  top: 53px;
  border: 1px solid rgba(255, 241, 195, 0.9);
  border-radius: 50%;
  box-shadow:
    0 0 18px rgba(255, 223, 143, 0.8),
    inset 0 0 18px rgba(255, 238, 187, 0.4);
  opacity: 0;
  pointer-events: none;
}

.wishing-panel.stage-falling .ring-release {
  animation: ring-release 0.76s ease-out both;
}

.planet-orbit-plane {
  position: absolute;
  z-index: 4;
  width: 208px;
  height: 208px;
  left: -24px;
  top: -26px;
  pointer-events: none;
  transform: rotate(-16deg) scaleY(0.29);
  transform-origin: center;
  opacity: 0.72;
}

.wishing-panel.stage-launch .planet-orbit-plane {
  opacity: 1;
}

.wishing-panel.stage-falling .planet-orbit-plane {
  opacity: 0.38;
}

.ring-orbit {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  animation: ring-orbit 3.6s linear infinite;
}

.ring-orbit::before,
.ring-orbit::after {
  content: '✦';
  position: absolute;
  left: 50%;
  width: 12px;
  margin-left: -6px;
  color: #fff3c2;
  font-size: 10px;
  line-height: 12px;
  text-align: center;
  text-shadow:
    0 0 7px #fff4c8,
    0 0 14px #ffd16f;
}

.ring-orbit::before { top: -6px; }
.ring-orbit::after { bottom: -6px; opacity: 0.62; }

.ring-orbit-one {
  animation-duration: 3.4s;
}

.ring-orbit-two {
  animation-duration: 4.6s;
  animation-direction: reverse;
}

.ring-orbit-two::before {
  top: auto;
  bottom: -6px;
  font-size: 7px;
}

.ring-orbit-two::after {
  top: -6px;
  bottom: auto;
  font-size: 8px;
}

.wishing-panel.stage-launch .ring-orbit {
  animation-duration: 1.15s;
}

.wishing-panel.stage-falling .ring-orbit {
  animation-duration: 7.5s;
}

.falling-star {
  position: absolute;
  z-index: 5;
  width: 42px;
  height: 42px;
  left: calc(50% + 66px);
  top: calc(12% + 48px);
  margin: -21px 0 0 -21px;
  opacity: 0;
  transform-origin: center;
}

.wishing-panel.stage-launch .falling-star {
  animation: star-on-ring 0.65s cubic-bezier(0.2, 0.8, 0.35, 1.2) both;
}

.wishing-panel.stage-falling .falling-star {
  animation: star-drop 1.18s cubic-bezier(0.38, 0, 0.84, 0.5) both;
}

.wishing-panel.stage-impact .falling-star,
.wishing-panel.stage-settled .falling-star {
  opacity: 0;
}

.star-aura {
  position: absolute;
  z-index: 0;
  width: 92px;
  height: 92px;
  left: -25px;
  top: -25px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 249, 216, 0.82) 0%, rgba(255, 213, 115, 0.34) 30%, transparent 68%);
  filter: blur(3px);
  opacity: 0.54;
  transform: scale(0.72);
}

.wishing-panel.stage-launch .star-aura {
  animation: star-aura-charge 0.65s ease-in-out both;
}

.wishing-panel.stage-falling .star-aura {
  animation: star-aura-fall 0.72s ease-in-out infinite;
}

.star-core {
  position: relative;
  z-index: 2;
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  color: #fff8d8;
  font-size: 34px;
  line-height: 1;
  text-shadow:
    0 0 8px #fff9dc,
    0 0 18px #ffd784,
    0 0 38px rgba(255, 209, 104, 0.9);
}

.star-core::before,
.star-core::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  border-radius: 999px;
  background: linear-gradient(90deg, transparent, rgba(255, 252, 229, 0.95), transparent);
  filter: blur(0.4px);
  opacity: 0.72;
  transform: translate(-50%, -50%);
  pointer-events: none;
}

.star-core::before {
  width: 78px;
  height: 2px;
  box-shadow: 0 0 10px rgba(255, 221, 132, 0.86);
}

.star-core::after {
  width: 2px;
  height: 78px;
  background: linear-gradient(180deg, transparent, rgba(255, 252, 229, 0.95), transparent);
  box-shadow: 0 0 10px rgba(255, 221, 132, 0.86);
}

.wishing-panel.stage-falling .star-core {
  animation: star-spin 0.8s linear infinite;
}

.star-trail {
  position: absolute;
  z-index: 1;
  width: 120px;
  height: 5px;
  left: 22px;
  top: 20px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(255, 247, 213, 0.95), rgba(255, 216, 124, 0.54) 34%, transparent);
  filter: blur(1px);
  opacity: 0;
  transform: rotate(var(--trail-start-angle, -79deg));
  transform-origin: left center;
}

.wishing-panel.stage-falling .star-trail {
  animation: trail-align 1.18s linear both;
}

.star-trail::before,
.star-trail::after {
  content: '✦';
  position: absolute;
  color: #fff3bf;
  text-shadow: 0 0 10px #ffd472;
}

.star-trail::before {
  right: 14px;
  top: -10px;
  font-size: 9px;
}

.star-trail::after {
  right: 42px;
  top: 1px;
  font-size: 6px;
  opacity: 0.72;
}

.star-streak {
  position: absolute;
  z-index: 1;
  height: 2px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(255, 245, 207, 0.88), transparent);
  filter: blur(0.5px);
  opacity: 0;
  transform: rotate(var(--trail-start-angle, -79deg));
  transform-origin: left center;
}

.star-streak-one {
  width: 94px;
  left: 29px;
  top: 11px;
}

.star-streak-two {
  width: 62px;
  left: 28px;
  top: 29px;
}

.wishing-panel.stage-falling .star-streak-one {
  animation: star-streak 0.76s 0.12s ease-out both;
}

.wishing-panel.stage-falling .star-streak-two {
  animation: star-streak 0.68s 0.26s ease-out both;
}

.impact-field {
  position: absolute;
  z-index: 4;
  width: 0;
  height: 0;
  left: 50%;
  top: var(--impact-top);
  opacity: 0;
}

.wishing-panel.stage-impact .impact-field,
.wishing-panel.stage-settled .impact-field {
  opacity: 1;
}

.impact-bloom,
.impact-flash,
.impact-flare,
.impact-rays,
.impact-wave,
.impact-residue {
  position: absolute;
  left: 0;
  top: 0;
  border-radius: 50%;
  pointer-events: none;
}

.impact-bloom {
  width: 310px;
  height: 310px;
  margin: -155px 0 0 -155px;
  background:
    radial-gradient(circle, rgba(255, 252, 229, 0.92) 0%, rgba(255, 222, 139, 0.42) 18%, rgba(118, 136, 255, 0.24) 42%, transparent 68%);
  filter: blur(6px);
  opacity: 0;
}

.wishing-panel.stage-impact .impact-bloom {
  animation: impact-bloom 0.86s ease-out both;
}

.impact-flash {
  width: 126px;
  height: 126px;
  margin: -57px 0 0 -57px;
  background: radial-gradient(circle, #fffdf0 0%, rgba(255, 231, 164, 0.85) 26%, transparent 70%);
  filter: blur(3px);
  opacity: 0;
}

.wishing-panel.stage-impact .impact-flash {
  animation: impact-flash 0.58s ease-out both;
}

.impact-flare {
  width: 300px;
  height: 4px;
  margin: -2px 0 0 -150px;
  background: linear-gradient(90deg, transparent, rgba(255, 251, 228, 0.96) 48%, #fff 50%, rgba(255, 251, 228, 0.96) 52%, transparent);
  box-shadow: 0 0 20px rgba(255, 223, 139, 0.92);
  opacity: 0;
}

.impact-flare::after {
  content: '';
  position: absolute;
  width: 4px;
  height: 242px;
  left: 50%;
  top: 50%;
  margin: -121px 0 0 -2px;
  background: linear-gradient(180deg, transparent, rgba(255, 251, 228, 0.96) 48%, #fff 50%, rgba(255, 251, 228, 0.96) 52%, transparent);
  box-shadow: 0 0 20px rgba(255, 223, 139, 0.92);
}

.wishing-panel.stage-impact .impact-flare {
  animation: impact-flare 0.64s ease-out both;
}

.impact-rays {
  width: 300px;
  height: 300px;
  margin: -150px 0 0 -150px;
  background: repeating-conic-gradient(
    from 0deg,
    rgba(255, 230, 156, 0.72) 0deg 3deg,
    transparent 3deg 18deg
  );
  -webkit-mask-image: radial-gradient(circle, #000 0%, rgba(0, 0, 0, 0.66) 28%, transparent 70%);
  mask-image: radial-gradient(circle, #000 0%, rgba(0, 0, 0, 0.66) 28%, transparent 70%);
  opacity: 0;
}

.wishing-panel.stage-impact .impact-rays {
  animation: impact-rays 0.82s ease-out both;
}

.impact-wave {
  border: 2px solid rgba(255, 234, 171, 0.86);
  box-shadow: 0 0 18px rgba(255, 217, 120, 0.42);
  opacity: 0;
}

.impact-wave-one {
  width: 74px;
  height: 74px;
  margin: -37px 0 0 -37px;
}

.impact-wave-two {
  width: 104px;
  height: 104px;
  margin: -52px 0 0 -52px;
  border-width: 1px;
}

.impact-wave-three {
  width: 44px;
  height: 44px;
  margin: -22px 0 0 -22px;
  border-color: rgba(255, 247, 211, 0.94);
  box-shadow:
    0 0 22px rgba(255, 228, 151, 0.74),
    inset 0 0 12px rgba(255, 241, 194, 0.42);
}

.wishing-panel.stage-impact .impact-wave-one {
  animation: impact-wave 0.68s ease-out both;
}

.wishing-panel.stage-impact .impact-wave-two {
  animation: impact-wave 0.78s 0.06s ease-out both;
}

.wishing-panel.stage-impact .impact-wave-three {
  animation: impact-wave 0.62s 0.11s ease-out both;
}

.impact-residue {
  width: 142px;
  height: 142px;
  margin: -71px 0 0 -71px;
  background: radial-gradient(circle, rgba(255, 232, 168, 0.28), transparent 68%);
  opacity: 0;
}

.wishing-panel.stage-settled .impact-residue {
  animation: residue-breathe 1.55s ease-in-out infinite;
}

.impact-spark {
  position: absolute;
  left: -7px;
  top: -7px;
  width: 14px;
  height: 14px;
  color: #fff2c5;
  font-size: 11px;
  line-height: 14px;
  text-shadow: 0 0 9px #ffd478;
  opacity: 0;
  will-change: transform, opacity;
}

.impact-spark:nth-of-type(3n) {
  font-size: 14px;
}

.impact-spark:nth-of-type(3n + 1) {
  font-size: 8px;
}

.wishing-panel.stage-impact .impact-spark {
  animation: spark-fly 0.86s var(--spark-delay) cubic-bezier(0.16, 0.72, 0.24, 1) both;
}

.wishing-copy {
  position: absolute;
  z-index: 7;
  left: 24px;
  right: 24px;
  bottom: calc(26px + env(safe-area-inset-bottom, 0px));
  text-align: center;
}

.wishing-copy h2 {
  margin: 0;
  color: #fff8de;
  font-size: 27px;
  font-weight: 700;
}

.wishing-copy > p:not(.wish-kicker) {
  margin: 8px auto 0;
  max-width: 300px;
  color: rgba(244, 241, 231, 0.72);
  font-size: 12.5px;
  line-height: 1.65;
}

.wishing-cost {
  display: inline-block;
  margin-top: 14px;
  padding: 6px 12px;
  border: 1px solid rgba(255, 225, 146, 0.23);
  border-radius: 999px;
  color: #f6d989;
  background: rgba(8, 12, 31, 0.42);
  font-size: 11px;
}

.result-panel {
  position: relative;
  z-index: 2;
  box-sizing: border-box;
  min-height: 100dvh;
  overflow: hidden;
  isolation: isolate;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding:
    calc(62px + env(safe-area-inset-top, 0px))
    18px
    calc(28px + env(safe-area-inset-bottom, 0px));
  text-align: center;
}

.result-cosmos {
  position: absolute;
  z-index: 0;
  width: 0;
  height: 0;
  left: 50%;
  top: 46%;
  pointer-events: none;
}

.result-bloom,
.result-halo,
.result-rays {
  position: absolute;
  left: 0;
  top: 0;
  border-radius: 50%;
  pointer-events: none;
}

.result-bloom {
  width: 470px;
  height: 470px;
  margin: -235px 0 0 -235px;
  background:
    radial-gradient(circle, rgba(255, 241, 194, 0.34) 0%, rgba(255, 213, 118, 0.24) 22%, rgba(105, 128, 255, 0.18) 46%, transparent 70%);
  filter: blur(5px);
  opacity: 0;
  animation: result-bloom-in 1.12s 0.04s ease-out both;
}

.result-halo {
  border: 1px solid rgba(255, 228, 154, 0.38);
  box-shadow:
    0 0 22px rgba(255, 218, 128, 0.25),
    inset 0 0 22px rgba(255, 231, 170, 0.12);
  opacity: 0;
}

.result-halo::before,
.result-halo::after {
  content: '✦';
  position: absolute;
  left: 50%;
  color: #fff0bd;
  text-shadow: 0 0 12px #ffd578;
}

.result-halo::before {
  top: -8px;
  margin-left: -7px;
  font-size: 13px;
}

.result-halo::after {
  bottom: -8px;
  margin-left: -5px;
  font-size: 9px;
}

.result-halo-one {
  width: 338px;
  height: 338px;
  margin: -169px 0 0 -169px;
  border-style: dashed;
  animation:
    result-halo-in 0.9s 0.18s ease-out both,
    result-halo-spin 18s 1.08s linear infinite;
}

.result-halo-two {
  width: 430px;
  height: 430px;
  margin: -215px 0 0 -215px;
  border-color: rgba(172, 190, 255, 0.28);
  border-style: dotted;
  animation:
    result-halo-in 1s 0.28s ease-out both,
    result-halo-spin-reverse 26s 1.28s linear infinite;
}

.result-rays {
  width: 410px;
  height: 410px;
  margin: -205px 0 0 -205px;
  background:
    repeating-conic-gradient(
      from 0deg,
      rgba(255, 232, 164, 0.3) 0deg 2deg,
      transparent 2deg 15deg,
      rgba(173, 190, 255, 0.14) 15deg 16deg,
      transparent 16deg 30deg
    );
  -webkit-mask-image: radial-gradient(circle, #000 0%, rgba(0, 0, 0, 0.72) 32%, transparent 70%);
  mask-image: radial-gradient(circle, #000 0%, rgba(0, 0, 0, 0.72) 32%, transparent 70%);
  opacity: 0;
  animation: result-rays-in 1.05s 0.08s cubic-bezier(0.16, 0.86, 0.26, 1) both;
}

.result-spark {
  position: absolute;
  width: 18px;
  height: 18px;
  left: -9px;
  top: -9px;
  color: #fff3c6;
  font-size: 12px;
  line-height: 18px;
  text-align: center;
  text-shadow:
    0 0 8px #fff2be,
    0 0 16px #ffd16d;
  opacity: 0;
  will-change: transform, opacity;
}

.result-spark:nth-of-type(3n) {
  font-size: 16px;
}

.result-spark:nth-of-type(3n + 1) {
  font-size: 9px;
}

.result-spark {
  animation: reward-spark-fly 1.16s var(--particle-delay) cubic-bezier(0.16, 0.68, 0.24, 1) both;
}

.result-kicker,
.result-card,
.result-actions,
.result-balance {
  position: relative;
  z-index: 2;
}

.result-kicker {
  margin: 0 0 14px;
  color: #f9d986;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.24em;
  animation:
    result-kicker-in 0.62s 0.12s cubic-bezier(0.16, 0.82, 0.26, 1) both,
    result-kicker-glow 1.8s 0.74s ease-in-out infinite;
}

.result-card {
  width: 100%;
  overflow: hidden;
  isolation: isolate;
  transform-style: flat;
  backface-visibility: hidden;
  -webkit-clip-path: inset(0 round 26px);
  clip-path: inset(0 round 26px);
  transform-origin: 50% 78%;
  border: 1px solid rgba(255, 233, 170, 0.65);
  border-radius: 26px;
  background:
    radial-gradient(circle at 50% 0%, rgba(255, 231, 162, 0.28), transparent 36%),
    linear-gradient(155deg, rgba(40, 43, 83, 0.94), rgba(25, 25, 55, 0.96));
  box-shadow:
    0 24px 70px rgba(0, 0, 0, 0.46),
    0 0 50px rgba(240, 187, 68, 0.15),
    inset 0 1px 0 rgba(255, 247, 214, 0.36);
  animation: reward-card-unfold 0.96s 0.14s cubic-bezier(0.16, 0.88, 0.26, 1.04) both;
  will-change: transform, opacity;
}

.result-card::before {
  content: '';
  position: absolute;
  z-index: 5;
  width: 44%;
  height: 170%;
  left: -68%;
  top: -34%;
  background: linear-gradient(
    90deg,
    transparent,
    rgba(255, 250, 222, 0.14) 28%,
    rgba(255, 255, 245, 0.82) 50%,
    rgba(255, 245, 207, 0.16) 72%,
    transparent
  );
  mix-blend-mode: screen;
  pointer-events: none;
  transform: rotate(16deg) skewX(-18deg);
  animation: result-card-shine 1.2s 0.78s ease-out both;
}

.result-cover {
  position: relative;
  border-radius: 25px 25px 0 0;
  -webkit-clip-path: inset(0 round 25px 25px 0 0);
  clip-path: inset(0 round 25px 25px 0 0);
  aspect-ratio: 1.55;
  display: grid;
  place-items: center;
  overflow: hidden;
  background:
    radial-gradient(circle at 50% 45%, #fff2c0 0%, #f3ca72 30%, #a66a2d 74%, #4e3151 100%);
}

.result-cover::after {
  content: '';
  position: absolute;
  inset: 8px;
  border: 1px solid rgba(255, 248, 219, 0.56);
  border-radius: 18px;
  pointer-events: none;
}

.result-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  animation: reward-cover-in 1.05s 0.34s cubic-bezier(0.18, 0.82, 0.25, 1) both;
}

.result-fallback {
  font-size: 68px;
  filter: drop-shadow(0 10px 18px rgba(75, 42, 8, 0.28));
  animation: reward-cover-in 1.05s 0.34s cubic-bezier(0.18, 0.82, 0.25, 1) both;
}

.result-copy {
  padding: 18px 18px 20px;
  animation: reward-copy-in 0.68s 0.4s cubic-bezier(0.16, 0.82, 0.26, 1) both;
}

.result-stars {
  color: #ffdc82;
  font-size: 11px;
  letter-spacing: 0.3em;
  text-shadow: 0 0 12px #efbf57;
}

.result-copy h2 {
  margin-top: 5px;
  color: #fff9e2;
  font-size: 25px;
  font-weight: 700;
}

.result-copy > p {
  margin: 7px 0 0;
  color: rgba(244, 241, 231, 0.68);
  font-size: 12px;
  line-height: 1.65;
}

.result-details {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 5px;
  margin-top: 12px;
}

.result-details span {
  padding: 4px 8px;
  border: 1px solid rgba(255, 226, 148, 0.2);
  border-radius: 999px;
  color: #f9dc92;
  background: rgba(5, 9, 27, 0.28);
  font-size: 9.5px;
  font-weight: 700;
}

.result-order {
  color: rgba(244, 241, 231, 0.45) !important;
  font-size: 9.5px !important;
  font-variant-numeric: tabular-nums;
}

.result-actions {
  display: flex;
  width: 100%;
  gap: 8px;
  margin-top: 18px;
  animation: result-actions-in 0.58s 0.74s cubic-bezier(0.16, 0.84, 0.26, 1) both;
}

.result-actions .wish-primary-btn,
.result-actions .wish-outline-btn {
  min-height: 48px;
}

.result-actions .wish-outline-btn {
  min-width: 102px;
}

.result-balance {
  margin: 12px 0 0;
  color: rgba(244, 241, 231, 0.55);
  font-size: 10.5px;
  animation: result-balance-in 0.52s 0.88s ease-out both;
}

.error-panel {
  margin-top: 92px;
  text-align: center;
}

.error-star {
  display: inline-grid;
  width: 68px;
  height: 68px;
  margin-bottom: 12px;
  place-items: center;
  border: 1px solid rgba(255, 224, 144, 0.38);
  border-radius: 50%;
  color: #ffe29a;
  background: rgba(255, 222, 135, 0.08);
  font-size: 31px;
  box-shadow: 0 0 30px rgba(255, 218, 123, 0.12);
}

.error-panel .error-note {
  color: #e9ca84;
  font-size: 10.5px;
}

@keyframes slow-spin {
  to { transform: rotate(360deg); }
}

@keyframes star-twinkle {
  0%, 100% { opacity: 0.35; transform: scale(0.82); }
  50% { opacity: 1; transform: scale(1.16); }
}

@keyframes meteor-fall {
  0%, 72% { opacity: 0; transform: translate(0, 0) rotate(-28deg); }
  76% { opacity: 0.9; }
  100% { opacity: 0; transform: translate(430px, 220px) rotate(-28deg); }
}

@keyframes cosmos-shimmer {
  0%, 100% { opacity: 0.58; }
  50% { opacity: 1; }
}

@keyframes rift-drift {
  0%, 100% { opacity: 0.4; transform: rotate(var(--rift-angle)) translate3d(-8px, 0, 0) scale(0.94); }
  50% { opacity: 0.68; transform: rotate(var(--rift-angle)) translate3d(12px, -8px, 0) scale(1.08); }
}

@keyframes screen-flash {
  0% { opacity: 0; }
  10% { opacity: 1; }
  34% { opacity: 0.44; }
  100% { opacity: 0; }
}

@keyframes planet-float {
  0%, 100% { transform: translateY(0) rotate(-1.5deg); }
  50% { transform: translateY(7px) rotate(1.5deg); }
}

@keyframes planet-charge {
  0% { transform: translate3d(0, 0, 0) scale(0.96); }
  22% { transform: translate3d(-2px, 1px, 0) rotate(-1deg) scale(0.98); }
  42% { transform: translate3d(2px, -1px, 0) rotate(1deg) scale(1.03); }
  62% { transform: translate3d(-1px, 0, 0) rotate(-0.6deg) scale(1.01); }
  82% { transform: translate3d(1px, 1px, 0) rotate(0.6deg) scale(1.04); }
  100% { transform: translate3d(0, 0, 0) scale(0.98); }
}

@keyframes planet-recoil {
  0% { transform: translate3d(0, 0, 0) scale(0.98); }
  16% { transform: translate3d(5px, -5px, 0) rotate(4deg) scale(1.035); }
  36% { transform: translate3d(-3px, 3px, 0) rotate(-2deg) scale(1.01); }
  58% { transform: translate3d(2px, -1px, 0) rotate(1deg) scale(1.02); }
  100% { transform: translate3d(0, 3px, 0) scale(1); }
}

@keyframes planet-jolt {
  0% { transform: translate3d(0, 3px, 0) rotate(0) scale(1); }
  18% { transform: translate3d(-9px, 10px, 0) rotate(-6deg) scale(1.05); }
  38% { transform: translate3d(7px, 4px, 0) rotate(4deg) scale(0.98); }
  58% { transform: translate3d(-5px, 7px, 0) rotate(-2.6deg) scale(1.025); }
  78% { transform: translate3d(3px, 4px, 0) rotate(1.4deg) scale(0.99); }
  100% { transform: translate3d(0, 2px, 0) rotate(0) scale(1); }
}

@keyframes planet-hover {
  0%, 100% { transform: translateY(2px); }
  50% { transform: translateY(7px); }
}

@keyframes planet-aura-charge {
  0% { opacity: 0.26; transform: scale(0.72); }
  45% { opacity: 0.58; transform: scale(0.9); }
  78% { opacity: 0.92; transform: scale(1.03); }
  100% { opacity: 0.52; transform: scale(0.92); }
}

@keyframes planet-aura-release {
  0% { opacity: 0.82; transform: scale(1.02); }
  24% { opacity: 0.62; transform: scale(1.08); }
  100% { opacity: 0.28; transform: scale(0.84); }
}

@keyframes planet-aura-impact {
  0% { opacity: 0.36; transform: scale(0.88); }
  28% { opacity: 1; transform: scale(1.2); }
  100% { opacity: 0.4; transform: scale(0.98); }
}

@keyframes planet-core-charge {
  0% { opacity: 0; transform: scale(0.25); }
  42% { opacity: 0.46; transform: scale(0.8); }
  78% { opacity: 1; transform: scale(1.35); }
  100% { opacity: 0.8; transform: scale(0.94); }
}

@keyframes planet-core-release {
  0% { opacity: 0.9; transform: scale(1); }
  38% { opacity: 1; transform: scale(1.7); }
  100% { opacity: 0; transform: scale(2.35); }
}

@keyframes ring-release {
  0% { opacity: 0; transform: scale(0.2); }
  18% { opacity: 0.96; }
  100% { opacity: 0; transform: scale(4.2); }
}

@keyframes ring-orbit {
  to { transform: rotate(360deg); }
}

@keyframes star-on-ring {
  0% { opacity: 0; transform: scale(0.25) rotate(-40deg); }
  34% { opacity: 1; transform: scale(1.18) rotate(12deg); }
  54% { opacity: 0.88; transform: scale(0.86) rotate(-4deg); }
  76% { opacity: 1; transform: scale(1.2) rotate(8deg); }
  100% { opacity: 1; transform: scale(0.92) rotate(0); }
}

@keyframes star-aura-charge {
  0% { opacity: 0.22; transform: scale(0.5); }
  46% { opacity: 0.58; transform: scale(0.92); }
  78% { opacity: 0.94; transform: scale(1.16); }
  100% { opacity: 0.66; transform: scale(0.92); }
}

@keyframes star-aura-fall {
  0%, 100% { opacity: 0.58; transform: scale(0.88); }
  50% { opacity: 0.96; transform: scale(1.16); }
}

@keyframes star-drop {
  0% {
    left: calc(50% + 66px);
    top: calc(12% + 48px);
    opacity: 1;
    transform: scale(0.92);
  }
  45% {
    left: calc(55% + 20px);
    top: 34%;
    opacity: 1;
    transform: scale(1.04);
  }
  100% {
    left: 50%;
    top: var(--impact-top);
    opacity: 1;
    transform: scale(1.22);
  }
}

@keyframes star-spin {
  to { transform: rotate(360deg); }
}

@keyframes trail-align {
  0% {
    opacity: 0;
    transform: rotate(var(--trail-start-angle, -79deg)) scaleX(0.08);
  }
  12% {
    opacity: 0.96;
    transform: rotate(var(--trail-start-angle, -79deg)) scaleX(1);
  }
  48% {
    opacity: 0.96;
    transform: rotate(var(--trail-mid-angle, -79deg)) scaleX(1.05);
  }
  100% {
    opacity: 0.96;
    transform: rotate(var(--trail-end-angle, -79deg)) scaleX(1.08);
  }
}

@keyframes star-streak {
  0% {
    opacity: 0;
    transform: rotate(var(--trail-start-angle, -79deg)) translateX(14px) scaleX(0.1);
  }
  34% {
    opacity: 0.86;
    transform: rotate(var(--trail-mid-angle, -79deg)) translateX(-18px) scaleX(0.86);
  }
  100% {
    opacity: 0;
    transform: rotate(var(--trail-end-angle, -79deg)) translateX(-42px) scaleX(1.35);
  }
}

@keyframes impact-bloom {
  0% { opacity: 0; transform: scale(0.12); }
  16% { opacity: 0.96; transform: scale(0.78); }
  54% { opacity: 0.54; transform: scale(1.12); }
  100% { opacity: 0; transform: scale(1.42); }
}

@keyframes impact-flash {
  0% { opacity: 0; transform: scale(0.2); }
  20% { opacity: 1; transform: scale(1.22); }
  100% { opacity: 0; transform: scale(1.86); }
}

@keyframes impact-flare {
  0% { opacity: 0; transform: scale(0.12) rotate(-4deg); }
  18% { opacity: 1; transform: scale(1.12) rotate(2deg); }
  100% { opacity: 0; transform: scale(1.42) rotate(7deg); }
}

@keyframes impact-rays {
  0% { opacity: 0; transform: scale(0.2) rotate(0); }
  18% { opacity: 1; transform: scale(0.76) rotate(6deg); }
  42% { opacity: 0.72; transform: scale(1.02) rotate(17deg); }
  100% { opacity: 0; transform: scale(1.38) rotate(38deg); }
}

@keyframes impact-wave {
  0% { opacity: 0.96; transform: scale(0.18); }
  55% { opacity: 0.68; }
  100% { opacity: 0; transform: scale(1.8); }
}

@keyframes residue-breathe {
  0%, 100% { opacity: 0.34; transform: scale(0.9); }
  50% { opacity: 0.74; transform: scale(1.08); }
}

@keyframes spark-fly {
  0% {
    opacity: 0;
    transform: rotate(var(--spark-angle)) translateY(-6px) scale(0.25);
  }
  12% { opacity: 1; }
  48% { opacity: 0.94; }
  100% {
    opacity: 0;
    transform: rotate(var(--spark-angle)) translateY(calc(-1 * var(--spark-distance))) scale(1.26);
  }
}

@keyframes ground-shake {
  0%, 100% { transform: translate(0, 0); }
  10% { transform: translate3d(-9px, 5px, 0) rotate(-0.32deg); }
  22% { transform: translate3d(9px, -4px, 0) rotate(0.32deg); }
  35% { transform: translate3d(-7px, 3px, 0) rotate(-0.22deg); }
  48% { transform: translate3d(6px, -2px, 0) rotate(0.2deg); }
  62% { transform: translate3d(-4px, 2px, 0) rotate(-0.12deg); }
  78% { transform: translate3d(3px, -1px, 0) rotate(0.08deg); }
}

@keyframes result-bloom-in {
  0% { opacity: 0; transform: scale(0.35); }
  38% { opacity: 0.94; transform: scale(0.98); }
  100% { opacity: 0.62; transform: scale(1.08); }
}

@keyframes result-halo-in {
  0% { opacity: 0; transform: scale(0.52) rotate(-24deg); }
  100% { opacity: 0.88; transform: scale(1) rotate(0); }
}

@keyframes result-halo-spin {
  to { transform: rotate(360deg); }
}

@keyframes result-halo-spin-reverse {
  to { transform: rotate(-360deg); }
}

@keyframes result-rays-in {
  0% { opacity: 0; transform: scale(0.16) rotate(-42deg); }
  55% { opacity: 0.94; transform: scale(1.06) rotate(5deg); }
  100% { opacity: 0.72; transform: scale(1) rotate(0); }
}

@keyframes reward-spark-fly {
  0% {
    opacity: 0;
    transform: rotate(var(--particle-angle)) translateY(-12px) scale(0.24);
  }
  14% { opacity: 1; }
  56% { opacity: 0.9; }
  100% {
    opacity: 0;
    transform: rotate(var(--particle-angle)) translateY(calc(-1 * var(--particle-distance))) scale(1.34);
  }
}

@keyframes result-kicker-in {
  from { opacity: 0; transform: translateY(12px) scale(0.88); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

@keyframes result-kicker-glow {
  0%, 100% { text-shadow: 0 0 7px rgba(255, 214, 121, 0.34); }
  50% { text-shadow: 0 0 16px rgba(255, 226, 150, 0.88), 0 0 28px rgba(238, 176, 67, 0.38); }
}

@keyframes reward-card-unfold {
  0% {
    opacity: 0;
    transform: perspective(900px) translateY(82px) rotateX(52deg) rotateZ(-5deg) scale(0.54);
  }
  58% {
    opacity: 1;
    transform: perspective(900px) translateY(-8px) rotateX(-5deg) rotateZ(1.5deg) scale(1.025);
  }
  100% {
    opacity: 1;
    transform: perspective(900px) translateY(0) rotateX(0) rotateZ(0) scale(1);
  }
}

@keyframes result-card-shine {
  0% { opacity: 0; transform: translateX(0) rotate(16deg) skewX(-18deg); }
  18% { opacity: 0.92; }
  100% { opacity: 0; transform: translateX(390%) rotate(16deg) skewX(-18deg); }
}

@keyframes reward-cover-in {
  from { opacity: 0.25; transform: scale(1.24); filter: blur(4px) brightness(1.3); }
  to { opacity: 1; transform: scale(1); filter: blur(0) brightness(1); }
}

@keyframes reward-copy-in {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes result-actions-in {
  from { opacity: 0; transform: translateY(16px) scale(0.96); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

@keyframes result-balance-in {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 360px) {
  .wish-entry {
    padding: 15px;
  }

  .entry-copy {
    max-width: 76%;
  }

  .wish-entry h2 {
    font-size: 19px;
  }

  .wish-entry-error {
    align-items: flex-start;
    flex-direction: column;
  }

  .result-actions {
    flex-direction: column;
  }

  .result-actions .wish-outline-btn {
    width: 100%;
  }
}

@media (max-height: 620px) {
  .wishing-panel {
    --impact-top: 55%;
  }

  .wishing-copy {
    bottom: calc(14px + env(safe-area-inset-bottom, 0px));
  }

  .wishing-copy h2 {
    font-size: 24px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .wish-entry *,
  .wish-overlay *,
  .wish-entry,
  .wish-overlay {
    animation-delay: 0s !important;
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-delay: 0s !important;
    transition-duration: 0.01ms !important;
  }
}
</style>
