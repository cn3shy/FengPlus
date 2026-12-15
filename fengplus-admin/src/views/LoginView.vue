<template>
  <div class="login-screen">
    <div class="login-card">
      <div class="brand-mark">🐝</div>
      <p class="brand-name">养成日记</p>
      <h1>管理后台</h1>
      <p class="login-desc">
        管理用户、三餐记录任务、兑换商品和订单。请使用管理员 ShyID 账号登录。
      </p>
      <div v-if="authError" class="auth-error">{{ authError }}</div>
      <el-button type="primary" size="large" class="login-btn" @click="goLogin">
        使用 ShyID 登录
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const authError = computed(() => (route.query.authError ? String(route.query.authError) : ''))

function goLogin() {
  const target = typeof route.query.redirect === 'string' ? route.query.redirect : '/admin/'
  window.location.href = `/api/auth/login?redirect=${encodeURIComponent(target)}`
}
</script>

<style scoped>
.login-screen {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(circle at 20% 10%, rgba(242, 169, 59, 0.2), transparent 35%),
    radial-gradient(circle at 80% 90%, rgba(255, 213, 107, 0.25), transparent 35%),
    var(--bg);
}

.login-card {
  width: min(420px, 100%);
  padding: 36px 32px 30px;
  border-radius: 24px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: 0 24px 60px rgba(75, 51, 22, 0.12);
  text-align: center;
}

.brand-mark {
  width: 62px;
  height: 62px;
  margin: 0 auto 12px;
  border-radius: 20px;
  display: grid;
  place-items: center;
  font-size: 32px;
  background: linear-gradient(145deg, #ffd56b, #f2a93b);
  box-shadow: 0 12px 26px rgba(217, 130, 43, 0.26);
}

.brand-name {
  margin: 0;
  font-size: 13px;
  letter-spacing: 0.14em;
  color: var(--amber-dark);
  font-weight: 700;
  text-transform: uppercase;
}

.login-card h1 {
  margin: 6px 0 10px;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.login-desc {
  margin: 0 0 24px;
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.7;
}

.auth-error {
  margin-bottom: 16px;
  padding: 10px 12px;
  border-radius: 12px;
  background: var(--rose-soft);
  color: #a44133;
  font-size: 13px;
  font-weight: 600;
}

.login-btn {
  width: 100%;
  min-height: 46px;
  font-weight: 700;
  border-radius: 13px;
}
</style>
