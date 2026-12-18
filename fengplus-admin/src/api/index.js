import { api, uploadImage } from './http'

export { api, uploadImage }

export function fetchMe() {
  return api.get('/api/auth/me')
}

export function logoutApi() {
  return api.post('/api/auth/logout')
}

export function fetchDashboard() {
  return api.get('/api/admin/dashboard')
}

export function fetchUsers(params) {
  const query = new URLSearchParams()
  query.set('keyword', params.keyword || '')
  query.set('page', String(params.page || 1))
  query.set('size', String(params.size || 10))
  return api.get(`/api/admin/users?${query.toString()}`)
}

export function updateUserStatus(id, status) {
  return api.put(`/api/admin/users/${id}/status`, { status })
}

export function deleteUser(id) {
  return api.del(`/api/admin/users/${id}`)
}

export function adjustPoints(data) {
  return api.post('/api/admin/points/adjust', data)
}

export function fetchTasks() {
  return api.get('/api/admin/tasks')
}

export function createTask(data) {
  return api.post('/api/admin/tasks', data)
}

export function updateTask(id, data) {
  return api.put(`/api/admin/tasks/${id}`, data)
}

export function deleteTask(id) {
  return api.del(`/api/admin/tasks/${id}`)
}

export function fetchGoods() {
  return api.get('/api/admin/goods')
}

export function createGoods(data) {
  return api.post('/api/admin/goods', data)
}

export function updateGoods(id, data) {
  return api.put(`/api/admin/goods/${id}`, data)
}

export function fetchGachaConfig() {
  return api.get('/api/admin/gacha/config')
}

export function updateGachaConfig(data) {
  return api.put('/api/admin/gacha/config', data)
}

export function fetchOrders(params) {
  const query = new URLSearchParams()
  query.set('status', params.status || '')
  query.set('keyword', params.keyword || '')
  query.set('page', String(params.page || 1))
  query.set('size', String(params.size || 10))
  return api.get(`/api/admin/orders?${query.toString()}`)
}

export function deliverOrder(id) {
  return api.put(`/api/admin/orders/${id}/deliver`)
}

export function cancelOrder(id) {
  return api.put(`/api/admin/orders/${id}/cancel`)
}

export function resendOrderMail(id) {
  return api.put(`/api/admin/orders/${id}/mail/resend`)
}

export function fetchMailConfig() {
  return api.get('/api/admin/mail/config')
}

export function saveMailConfig(data) {
  return api.put('/api/admin/mail/config', data)
}

export function sendTestMail(recipient) {
  return api.post('/api/admin/mail/test', { recipient })
}

export function fetchAiUsage(limit = 50) {
  return api.get(`/api/admin/ai-usage?limit=${limit}`)
}
