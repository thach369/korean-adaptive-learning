const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(message, status, data) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.data = data
  }
}

export async function apiClient(path, options = {}) {
  const token = localStorage.getItem('accessToken')
  const headers = new Headers(options.headers || {})

  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers })
  const contentType = response.headers.get('content-type') || ''
  const data = response.status === 204
    ? null
    : contentType.includes('application/json')
      ? await response.json()
      : await response.text()

  if (!response.ok) {
    if (response.status === 401) {
      localStorage.removeItem('accessToken')
      window.dispatchEvent(new CustomEvent('auth:unauthorized'))
    }
    const message = data?.message || data?.error || `Yêu cầu thất bại (${response.status})`
    throw new ApiError(message, response.status, data)
  }

  return data
}

export const get = (path) => apiClient(path)
export const post = (path, body) => apiClient(path, { method: 'POST', body: JSON.stringify(body) })
export const put = (path, body) => apiClient(path, { method: 'PUT', body: JSON.stringify(body) })
