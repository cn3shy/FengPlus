<template>
  <div class="forbidden-screen">
    <div class="forbidden-card">
      <span class="forbidden-icon">🔒</span>
      <h1>无权限访问管理端</h1>
      <p>
        当前登录账号<strong>{{ authState.user?.nickname || '' }}</strong>不是管理员。
        如需管理权限，请在 ShyID 成员管理中为当前应用授予 Admin 或 Owner 身份。
      </p>
      <div class="actions">
        <el-button type="primary" @click="goHome">返回用户端</el-button>
        <el-button @click="doLogout">退出并切换账号</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { authState, logout } from '@/auth'

const router = useRouter()

function goHome() {
  window.location.href = '/'
}

async function doLogout() {
  await logout()
  router.replace('/login')
}
</script>

<style scoped>
.forbidden-screen {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: var(--bg);
}

.forbidden-card {
  width: min(460px, 100%);
  padding: 36px 32px;
  border-radius: 24px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: 0 20px 50px rgba(75, 51, 22, 0.1);
  text-align: center;
}

.forbidden-icon {
  font-size: 46px;
}

.forbidden-card h1 {
  margin: 14px 0 10px;
  font-size: 22px;
  font-weight: 800;
}

.forbidden-card p {
  margin: 0 0 22px;
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.7;
}

.forbidden-card strong {
  color: var(--ink);
  margin: 0 2px;
}

.actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
}
</style>
