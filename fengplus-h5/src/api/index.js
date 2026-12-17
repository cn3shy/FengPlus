import { api, uploadImage } from './http'

export { api, uploadImage }

export function fetchMe() {
  return api.get('/api/auth/me')
}

export function logoutApi() {
  return api.post('/api/auth/logout')
}

export function fetchDayMeals(date) {
  const query = date ? `?date=${encodeURIComponent(date)}` : ''
  return api.get(`/api/meals${query}`)
}

export function createMeal(data) {
  return api.post('/api/meals', data)
}

export function updateMeal(id, data) {
  return api.put(`/api/meals/${id}`, data)
}

export function deleteMeal(id) {
  return api.del(`/api/meals/${id}`)
}

export function estimateMeal(fileIds) {
  return api.post('/api/meals/estimate', { fileIds })
}

export function fetchDailyStats(date) {
  return api.get(`/api/stats/daily?date=${encodeURIComponent(date)}`)
}

export function fetchWeeklyStats(date) {
  return api.get(`/api/stats/weekly?date=${encodeURIComponent(date)}`)
}

export function fetchMonthlyStats(month) {
  return api.get(`/api/stats/monthly?month=${encodeURIComponent(month)}`)
}

export function fetchTasks() {
  return api.get('/api/tasks')
}

export function fetchBalance() {
  return api.get('/api/points/balance')
}

export function fetchPointsLogs(page = 1, size = 20) {
  return api.get(`/api/points/logs?page=${page}&size=${size}`)
}

export function fetchLeaderboard() {
  return api.get('/api/points/leaderboard')
}

export function fetchGoods() {
  return api.get('/api/goods')
}

export function fetchGacha() {
  return api.get('/api/gacha')
}

export function drawGacha(requestId) {
  return api.post('/api/gacha/draw', { requestId })
}

export function createExchange(goodsId, remark = '') {
  return api.post('/api/exchanges', { goodsId, remark })
}

export function fetchMyExchanges(page = 1, size = 10) {
  return api.get(`/api/exchanges?page=${page}&size=${size}`)
}
