export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

function handleUnauthorized(status) {
  if (status === 401) {
    window.dispatchEvent(new CustomEvent('fp:unauthorized'))
  }
  if (status === 403) {
    window.dispatchEvent(new CustomEvent('fp:forbidden'))
}
}

export async function request(path, options = {}) {
  const method = options.method || 'GET'
  const headers = { Accept: 'application/json', ...(options.headers || {}) }
  let body = options.body
  if (body !== undefined && !(body instanceof FormData)) {
    headers['Content-Type'] = 'application/json'
    body = JSON.stringify(body)
  }
  let response
  try {
    response = await fetch(path, { method, headers, credentials: 'include', body })
  } catch {
    throw new ApiError('网络连接失败，请稍后重试', 0)
  }
  let payload = null
  const text = await response.text()
  if (text) {
    try {
      payload = JSON.parse(text)
    } catch {
      payload = null
    }
  }
  if (!response.ok || (payload && typeof payload.code === 'number' && payload.code !== 0)) {
    handleUnauthorized(response.status)
    throw new ApiError(payload?.message || `请求失败（${response.status}）`, response.status)
  }
  if (payload && Object.prototype.hasOwnProperty.call(payload, 'data')) {
    return payload.data
  }
  return payload
}

export const api = {
  get: (path, options) => request(path, { ...options, method: 'GET' }),
  post: (path, body, options) => request(path, { ...options, method: 'POST', body }),
  put: (path, body, options) => request(path, { ...options, method: 'PUT', body }),
  del: (path, options) => request(path, { ...options, method: 'DELETE' }),
}

export async function uploadImage(file, scope = '') {
  const form = new FormData()
  form.append('file', file)
  const query = scope ? `?scope=${encodeURIComponent(scope)}` : ''
  return request(`/api/files/upload${query}`, { method: 'POST', body: form })
}
