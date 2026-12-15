import { reactive } from 'vue'
import { fetchMe, logoutApi } from '@/api'

export const authState = reactive({
  user: null,
  loaded: false,
})

let loadingPromise = null

export async function loadAuth(force = false) {
  if (authState.loaded && !force) {
    return authState.user
  }
  if (loadingPromise) {
    return loadingPromise
  }
  loadingPromise = fetchMe()
    .then((user) => {
      authState.user = user
      return user
    })
    .catch(() => {
      authState.user = null
      return null
    })
    .finally(() => {
      authState.loaded = true
      loadingPromise = null
    })
  return loadingPromise
}

export function clearAuth() {
  authState.user = null
  authState.loaded = true
}

if (typeof window !== 'undefined') {
  window.addEventListener('fp:forbidden', () => {
    authState.user = null
    authState.loaded = true
  })
}

export async function logout() {
  try {
    await logoutApi()
  } catch {
    // 即使请求失败也清理本地状态
  }
  clearAuth()
}

export function setAuthUser(user) {
  authState.user = user
  authState.loaded = true
}
