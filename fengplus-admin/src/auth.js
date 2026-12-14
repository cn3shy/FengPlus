import { reactive } from 'vue'
import { fetchMe, logoutApi } from '@/api'

export const authState = reactive({
  user: null,
  loaded: false,
})

let loadingPromise = null

export async function loadAuth(force = false) {
  if (authState.loaded && !force) return authState.user
  if (loadingPromise) return loadingPromise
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

export async function logout() {
  try {
    await logoutApi()
  } catch {
    // 忽略退出请求失败
  }
  clearAuth()
}
