<template>
  <div class="app-shell">
    <router-view />
    <BottomNav v-if="showTab" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import BottomNav from '@/components/BottomNav.vue'
import { authState, clearAuth } from '@/auth'

const route = useRoute()
const router = useRouter()

const showTab = computed(() => Boolean(route.meta.showTab) && Boolean(authState.user))

function handleUnauthorized() {
  clearAuth()
  if (route.name !== 'login') {
    router.replace({ name: 'login', query: { redirect: route.fullPath } })
  }
}

function handleToast(event) {
  const message = event?.detail
  if (message) {
    showToast({ message: String(message), duration: 2200 })
  }
}

onMounted(() => {
  window.addEventListener('fp:unauthorized', handleUnauthorized)
  window.addEventListener('fp:toast', handleToast)
})

onBeforeUnmount(() => {
  window.removeEventListener('fp:unauthorized', handleUnauthorized)
  window.removeEventListener('fp:toast', handleToast)
})
</script>
