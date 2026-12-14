<template>
  <div class="login-page">
    <div class="login-art">
      <div class="sun-glow"></div>
      <div class="bee-card">
        <span class="bee">🐝</span>
        <div class="honeycomb">
          <i v-for="n in 7" :key="n"></i>
        </div>
      </div>
      <h1>FengPlus</h1>
      <p class="tagline">好好吃饭，认真生活</p>
    </div>

    <div class="login-panel card">
      <div v-if="authError" class="auth-error">
        {{ authError }}
      </div>
      <h2>欢迎回来</h2>
      <p class="login-desc">
        记录每天的三餐，让 AI 帮你估算热量与消费，完成任务收集小蜜蜂，兑换心仪好礼。
      </p>
      <button class="btn-primary login-btn" type="button" @click="startLogin">
        <span>使用 ShyID 登录</span>
        <van-icon name="arrow" />
      </button>
      <p class="login-tip">登录即表示同意使用 ShyID 统一账号访问 FengPlus</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const authError = computed(() => route.query.authError ? String(route.query.authError) : '')
const redirectPath = computed(() => {
  const value = route.query.redirect
  if (typeof value === 'string' && value.startsWith('/') && !value.startsWith('//')) {
    return value
  }
  return ''
})

function startLogin() {
  window.location.href = redirectPath.value
    ? `/api/auth/login?redirect=${encodeURIComponent(redirectPath.value)}`
    : '/api/auth/login'
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  padding: 36px 20px 28px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background:
    radial-gradient(circle at 50% 14%, rgba(255, 213, 107, 0.65), transparent 46%),
    linear-gradient(180deg, #fff4dc 0%, #fff8ec 62%, #fff8ec 100%);
}

.login-art {
  position: relative;
  text-align: center;
  padding-top: 26px;
}

.sun-glow {
  position: absolute;
  top: 0;
  left: 50%;
  width: 210px;
  height: 210px;
  transform: translateX(-50%);
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 208, 102, 0.6), rgba(255, 208, 102, 0) 70%);
  pointer-events: none;
}

.bee-card {
  position: relative;
  width: 132px;
  height: 132px;
  margin: 0 auto 20px;
  border-radius: 40px;
  background: linear-gradient(145deg, #ffd56b, #f2a93b);
  box-shadow: 0 22px 40px rgba(217, 130, 43, 0.28);
  display: grid;
  place-items: center;
  transform: rotate(-4deg);
}

.bee {
  font-size: 66px;
  transform: rotate(4deg);
  filter: drop-shadow(0 6px 8px rgba(133, 85, 22, 0.2));
}

.honeycomb {
  position: absolute;
  inset: 0;
  opacity: 0.25;
}

.honeycomb i {
  position: absolute;
  width: 22px;
  height: 22px;
  border: 2px solid #fff7e3;
  border-radius: 6px;
  transform: rotate(30deg);
}

.honeycomb i:nth-child(1) { top: 14px; left: 18px; }
.honeycomb i:nth-child(2) { top: 14px; right: 18px; }
.honeycomb i:nth-child(3) { bottom: 16px; left: 16px; }
.honeycomb i:nth-child(4) { bottom: 16px; right: 16px; }
.honeycomb i:nth-child(5) { top: 52px; left: 8px; width: 14px; height: 14px; }
.honeycomb i:nth-child(6) { top: 52px; right: 8px; width: 14px; height: 14px; }
.honeycomb i:nth-child(7) { top: 54px; right: 58px; width: 12px; height: 12px; }

.login-art h1 {
  margin: 0;
  font-size: 34px;
  letter-spacing: -0.04em;
  font-weight: 850;
  color: var(--ink);
}

.tagline {
  margin: 8px 0 0;
  color: var(--ink-soft);
  font-size: 15px;
  letter-spacing: 0.12em;
}

.login-panel {
  padding: 24px 20px 20px;
  margin-top: 34px;
  border-radius: 26px;
}

.login-panel h2 {
  margin: 0 0 8px;
  font-size: 21px;
  font-weight: 800;
}

.login-desc {
  margin: 0 0 20px;
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.7;
}

.login-btn {
  min-height: 52px;
}

.login-tip {
  margin: 14px 0 0;
  text-align: center;
  color: #a99783;
  font-size: 11.5px;
}

.auth-error {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: var(--rose-soft);
  color: #a44133;
  font-size: 13px;
  font-weight: 600;
}
</style>
